package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.CraftBalanceAccount;
import com.ruoyi.system.domain.CraftBalanceLog;
import com.ruoyi.system.domain.CraftMember;
import com.ruoyi.system.domain.CraftMemberCoupon;
import com.ruoyi.system.domain.CraftMessage;
import com.ruoyi.system.domain.CraftPackage;
import com.ruoyi.system.domain.CraftPointsAccount;
import com.ruoyi.system.domain.CraftSettleRequest;
import com.ruoyi.system.domain.CraftSettlement;
import com.ruoyi.system.domain.CraftSettlementItem;
import com.ruoyi.system.domain.CraftTableSeat;
import com.ruoyi.system.domain.CraftTableSession;
import com.ruoyi.system.mapper.CraftMemberMapper;
import com.ruoyi.system.mapper.CraftPackageMapper;
import com.ruoyi.system.mapper.CraftSettlementMapper;
import com.ruoyi.system.mapper.CraftTableMapper;
import com.ruoyi.system.service.ICraftBalanceService;
import com.ruoyi.system.service.ICraftCouponService;
import com.ruoyi.system.service.ICraftInviteService;
import com.ruoyi.system.service.ICraftMemberCodeService;
import com.ruoyi.system.service.ICraftMessageService;
import com.ruoyi.system.service.ICraftPackageService;
import com.ruoyi.system.service.ICraftPointsService;
import com.ruoyi.system.service.ICraftRuleService;
import com.ruoyi.system.service.ICraftSettlementService;
import com.ruoyi.system.service.ICraftTableService;

@Service
public class CraftSettlementServiceImpl implements ICraftSettlementService
{
    private static final Set<String> CHANNELS = Set.of(CHANNEL_STORED, CHANNEL_MEITUAN, CHANNEL_DOUYIN, CHANNEL_ONSITE);

    private static final Map<String, String> CHANNEL_LABELS = Map.of(
            CHANNEL_STORED, "储值", CHANNEL_MEITUAN, "美团", CHANNEL_DOUYIN, "抖音", CHANNEL_ONSITE, "现场支付");

    private static final long REVOKE_WINDOW_MILLIS = 24 * 60 * 60 * 1000L;

    /** 结算里单独授权的两个操作（PRD 第 3 节）：储值扣款、改选套餐。没有授权的账号仍可用其他渠道、按系统匹配的套餐结算 */
    private static final String PERM_STORED = "craft:settle:stored";
    private static final String PERM_CHANGE = "craft:settle:change";

    @Autowired
    private CraftTableMapper tableMapper;

    @Autowired
    private CraftSettlementMapper settlementMapper;

    @Autowired
    private ICraftMessageService messageService;

    @Autowired
    private CraftPackageMapper packageMapper;

    @Autowired
    private CraftMemberMapper memberMapper;

    @Autowired
    private ICraftTableService tableService;

    @Autowired
    private ICraftPackageService packageService;

    @Autowired
    private ICraftPointsService pointsService;

    @Autowired
    private ICraftRuleService ruleService;

    @Autowired
    private ICraftBalanceService balanceService;

    @Autowired
    private ICraftInviteService inviteService;

    @Autowired
    private ICraftMemberCodeService memberCodeService;

    @Autowired
    private ICraftCouponService couponService;

    @Override public List<CraftSettlement> selectSettlementList(CraftSettlement settlement) { return settlementMapper.selectSettlementList(settlement); }
    @Override public CraftSettlement selectSettlementById(Long settleId) { return settlementMapper.selectSettlementById(settleId); }
    @Override public List<CraftSettlement> selectMemberSettlements(Long memberId) { return settlementMapper.selectMemberSettlements(memberId); }

    @Override
    public Map<String, Object> preview(Long seatId)
    {
        CraftTableSeat seat = requireSeat(seatId);
        CraftTableSession session = tableMapper.selectActiveSession(seatId);
        if (session == null) throw new ServiceException("该台位未开台");
        int minutes = actualMinutes(session.getOpenTime(), new Date());
        String bizType = bizTypeOf(seat);
        Map<String, Object> result = new HashMap<>();
        result.put("sessionId", session.getSessionId());
        result.put("seatName", seat.getSeatName());
        result.put("bizType", bizType);
        result.put("openTime", session.getOpenTime());
        result.put("actualMinutes", minutes);
        result.put("minMinutes", ruleService.getInt("craft.settle.minMinutes"));
        result.put("graceMinutes", ruleService.getInt("craft.settle.graceMinutes"));
        result.put("customerName", session.getCustomerName());
        if (session.getMemberId() != null)
        {
            CraftMember member = memberMapper.selectMemberById(session.getMemberId());
            if (member != null)
            {
                result.put("member", memberBrief(member));
                result.put("coupons", couponService.listUsableForSettle(member.getMemberId(), bizType));
            }
        }
        result.put("matchedPackage", CraftPackage.BIZ_BEAD.equals(bizType) ? packageService.matchByDuration(bizType, minutes) : null);
        CraftPackage query = new CraftPackage();
        query.setBizType(bizType);
        query.setStatus(CraftPackage.STATUS_ON);
        result.put("packages", packageMapper.selectPackageList(query));
        return result;
    }

    @Override
    @Transactional
    public CraftSettlement settle(CraftSettleRequest request, String username)
    {
        if (request == null || request.getSeatId() == null || request.getSessionId() == null) throw new ServiceException("请选择要结算的台位");
        if (request.getPayChannel() == null || !CHANNELS.contains(request.getPayChannel())) throw new ServiceException("请选择支付渠道");
        if (CHANNEL_STORED.equals(request.getPayChannel()) && !SecurityUtils.hasPermi(PERM_STORED)) throw new ServiceException("当前账号没有储值扣款的权限，请改选其他渠道");
        // 加锁顺序和小程序下预约、核销开台一致：先会员、后台位，避免两边各拿着一把锁互相等
        if (request.getMemberId() != null) tableMapper.lockMember(request.getMemberId());
        CraftTableSeat seat = tableMapper.selectSeatForUpdate(request.getSeatId());
        if (seat == null) throw new ServiceException("台位不存在");
        CraftTableSession session = tableMapper.selectActiveSessionForUpdate(request.getSeatId());
        // 结算窗口打开期间台位可能已被他人结束并重新开台，必须与预览时的开台记录一致
        if (session == null || !session.getSessionId().equals(request.getSessionId())) throw new ServiceException("开台状态已变化，请刷新后重试");

        Long memberId = request.getMemberId() != null ? request.getMemberId() : session.getMemberId();
        CraftMember member = memberId == null ? null : memberMapper.selectMemberById(memberId);
        if (memberId != null && member == null) throw new ServiceException("会员不存在");
        if (member != null && session.getMemberId() == null)
        {
            if (CraftMember.STATUS_DISABLED.equals(member.getStatus())) throw new ServiceException("该会员已停用");
            tableMapper.lockMember(memberId);
            tableMapper.updateSessionMember(session.getSessionId(), memberId);
        }
        else if (member != null && !memberId.equals(session.getMemberId()))
        {
            throw new ServiceException("开台已关联其他会员，不能更换");
        }

        Date closeTime = new Date();
        int minutes = actualMinutes(session.getOpenTime(), closeTime);
        String bizType = bizTypeOf(seat);
        String reason = trim(request.getChangeReason());

        CraftSettlement settlement = new CraftSettlement();
        settlement.setSettleNo(newSettleNo());
        settlement.setSessionId(session.getSessionId());
        settlement.setSeatId(seat.getSeatId());
        settlement.setMemberId(memberId);
        settlement.setBizType(bizType);
        settlement.setOpenTime(session.getOpenTime());
        settlement.setCloseTime(closeTime);
        settlement.setActualMinutes(minutes);
        settlement.setPayChannel(request.getPayChannel());
        settlement.setDeductAmount(BigDecimal.ZERO);
        settlement.setCashAmount(BigDecimal.ZERO);
        settlement.setDeductGift(BigDecimal.ZERO);
        settlement.setDeductRebate(BigDecimal.ZERO);
        settlement.setDeductPrincipal(BigDecimal.ZERO);
        settlement.setChanged(false);
        settlement.setRemark(trim(request.getRemark()));
        settlement.setCreateBy(username);
        settlement.setCreateTime(closeTime);

        List<CraftPackage> finalPackages = new ArrayList<>();
        if (member == null)
        {
            settlement.setNoScoreReason("未关联会员");
        }
        else
        {
            List<CraftPackage> chosen = loadChosenPackages(request.getPackageIds(), bizType);
            if (CraftPackage.BIZ_BEAD.equals(bizType))
            {
                CraftPackage matched = packageService.matchByDuration(bizType, minutes);
                if (matched != null)
                {
                    settlement.setMatchedPackageId(matched.getPackageId());
                    settlement.setMatchedPackageName(matched.getPackageName());
                }
                if (chosen.size() > 1) throw new ServiceException("拼豆台位只能选择一个套餐");
                boolean changed = !chosen.isEmpty() && (matched == null || !matched.getPackageId().equals(chosen.get(0).getPackageId()));
                if (changed)
                {
                    if (!SecurityUtils.hasPermi(PERM_CHANGE)) throw new ServiceException("当前账号没有改选套餐的权限，请按系统匹配的套餐结算");
                    if (reason == null) throw new ServiceException("改选套餐必须填写原因");
                    settlement.setChanged(true);
                    settlement.setChangeReason(reason);
                    finalPackages.addAll(chosen);
                }
                else if (matched != null)
                {
                    finalPackages.add(matched);
                }
                else
                {
                    settlement.setNoScoreReason(minutes < ruleService.getInt("craft.settle.minMinutes") ? "低于最短计分时长" : "没有可匹配的套餐");
                }
            }
            else
            {
                // 美甲等手动选择类服务：店员选择一项或多项套餐，扣款、积分、返利都按合计
                if (chosen.isEmpty()) throw new ServiceException("请选择美甲套餐");
                finalPackages.addAll(chosen);
            }
        }

        BigDecimal storedAmount = BigDecimal.ZERO;
        int points = 0;
        for (CraftPackage pkg : finalPackages)
        {
            storedAmount = storedAmount.add(pkg.getStoredPrice());
            points += pkg.getPoints();
        }
        settlement.setStoredAmount(storedAmount);
        settlement.setCouponDiscount(BigDecimal.ZERO);
        settlement.setPoints(points);

        // 优惠券自动核销抵扣：支持储值 / 现场支付，不可与美团/抖音团购叠加；锁定并校验放在消耗会员码之前，防止券失效时白费顾客的码
        CraftMemberCoupon usedCoupon = null;
        BigDecimal couponDiscount = BigDecimal.ZERO;
        if (request.getMemberCouponId() != null)
        {
            if (member == null) throw new ServiceException("使用优惠券必须关联会员");
            if (finalPackages.isEmpty() || storedAmount.signum() <= 0) throw new ServiceException("未匹配到套餐，不能使用优惠券");
            if (!CHANNEL_STORED.equals(request.getPayChannel()) && !CHANNEL_ONSITE.equals(request.getPayChannel()))
            {
                throw new ServiceException("美团/抖音团购渠道不可叠加门店优惠券");
            }
            usedCoupon = couponService.lockAndValidateForSettle(request.getMemberCouponId(), memberId, bizType, storedAmount, closeTime);
            couponDiscount = couponService.calculateDiscount(usedCoupon, storedAmount);
            settlement.setMemberCouponId(usedCoupon.getMemberCouponId());
            settlement.setCouponName(usedCoupon.getCouponName());
            settlement.setCouponDiscount(couponDiscount);
        }

        BigDecimal payableAmount = storedAmount.subtract(couponDiscount);
        if (payableAmount.signum() < 0) payableAmount = BigDecimal.ZERO;

        BigDecimal actualDeduct = BigDecimal.ZERO;
        BigDecimal cashAmount = BigDecimal.ZERO;
        if (CHANNEL_STORED.equals(request.getPayChannel()))
        {
            // 储值渠道：必须关联会员且匹配到套餐；余额不足折后应付但 > 0 时支持勾选「混合支付（余额 + 现场补差价）」
            if (member == null) throw new ServiceException("储值支付必须关联会员");
            // 使用余额前必须绑定手机号（PRD 7.1 第 3 条）
            if (member.getPhone() == null || member.getPhone().isEmpty()) throw new ServiceException("该会员未绑定手机号，不能使用余额。请让顾客在小程序「我的」里绑定手机号");
            if (finalPackages.isEmpty()) throw new ServiceException("未匹配到套餐，不能使用储值支付，请改选套餐或选择其他渠道");
            if (payableAmount.signum() > 0)
            {
                CraftBalanceAccount account = balanceService.getAccount(memberId);
                BigDecimal spendable = balanceService.spendable(account);
                if (spendable.compareTo(payableAmount) >= 0)
                {
                    actualDeduct = payableAmount;
                }
                else if (spendable.signum() > 0 && Boolean.TRUE.equals(request.getAllowMixed()))
                {
                    actualDeduct = spendable;
                    cashAmount = payableAmount.subtract(spendable);
                }
                else
                {
                    throw new ServiceException("余额不足：需 " + payableAmount.setScale(2, RoundingMode.HALF_UP) + " 元，可用 " + spendable.setScale(2, RoundingMode.HALF_UP) + " 元。可勾选混合支付（现场补差价）或改选其他渠道");
                }
                // 储值扣款必须有顾客出示会员码的证明。必须放在所有校验的最后：Redis 删除不随事务回滚，前面的校验不通过时不能废掉顾客的码
                String memberCode = trim(request.getMemberCode());
                if (memberCode != null)
                {
                    if (!memberId.equals(memberCodeService.consume(memberCode))) throw new ServiceException("扫到的会员码不是本次结算的会员，请让该会员出示会员码");
                }
                else if (!memberCodeService.useVerified(memberId, username, session.getSessionId()))
                {
                    throw new ServiceException("储值扣款请让顾客出示会员码");
                }
            }
        }
        settlement.setCashAmount(cashAmount);

        tableService.closeTable(seat.getSeatId(), username);
        settlementMapper.insertSettlement(settlement);
        if (usedCoupon != null)
        {
            couponService.markUsedForSettlement(usedCoupon, settlement.getSettleNo(), closeTime, username);
        }
        for (CraftPackage pkg : finalPackages)
        {
            CraftSettlementItem item = new CraftSettlementItem();
            item.setSettleId(settlement.getSettleId());
            item.setPackageId(pkg.getPackageId());
            item.setPackageName(pkg.getPackageName());
            item.setBizType(pkg.getBizType());
            item.setMatchType(pkg.getMatchType());
            item.setDurationMinutes(pkg.getDurationMinutes());
            item.setStoredPrice(pkg.getStoredPrice());
            item.setPoints(pkg.getPoints());
            settlementMapper.insertItem(item);
        }
        tableMapper.updateSessionSettle(session.getSessionId(), settlement.getSettleId());
        if (CHANNEL_STORED.equals(request.getPayChannel()) && actualDeduct.signum() > 0)
        {
            CraftBalanceLog log = balanceService.deduct(memberId, ICraftBalanceService.BIZ_SETTLE, settlement.getSettleNo(), actualDeduct,
                    "到店消费 · " + packageNames(finalPackages), username);
            settlementMapper.updateDeduct(settlement.getSettleId(), actualDeduct, log.getChangeGift().negate(), log.getChangeRebate().negate(), log.getChangePrincipal().negate());
            settlement.setDeductAmount(actualDeduct);
        }
        if (member != null && points > 0)
        {
            pointsService.changeAvailable(memberId, ICraftPointsService.BIZ_SETTLE, settlement.getSettleNo(), points,
                    "到店消费 · " + packageNames(finalPackages), username, null, false);
        }
        settlement.setItems(settlementMapper.selectItemsBySettleId(settlement.getSettleId()));
        if (member != null) notifySettled(settlement, username);
        inviteService.onSettled(settlement, username);
        return settlementMapper.selectSettlementById(settlement.getSettleId());
    }

    @Override
    @Transactional
    public void revoke(Long settleId, String reason, String username)
    {
        String value = trim(reason);
        if (value == null) throw new ServiceException("请填写撤销原因");
        CraftSettlement settlement = settlementMapper.selectSettlementForUpdate(settleId);
        if (settlement == null) throw new ServiceException("消费单不存在");
        if (!CraftSettlement.STATUS_DONE.equals(settlement.getStatus())) throw new ServiceException("消费单已撤销");
        if (System.currentTimeMillis() - settlement.getCreateTime().getTime() > REVOKE_WINDOW_MILLIS) throw new ServiceException("只能撤销 24 小时内的结算");
        if (settlementMapper.revokeSettlement(settleId, username, value, new Date()) != 1) throw new ServiceException("消费单状态已变化");
        if (settlement.getMemberId() != null && settlement.getPoints() > 0)
        {
            // 积分可能已被使用，冲回后允许为负，之后获得的积分优先抵扣
            pointsService.changeAvailable(settlement.getMemberId(), ICraftPointsService.BIZ_SETTLE_REVOKE, settlement.getSettleNo(), -settlement.getPoints(),
                    "撤销结算", username, value, true);
        }
        // 储值扣款按原扣款明细退回到赠送金、返利金、本金（PRD 9 第 6 条）
        if (settlement.getDeductAmount() != null && settlement.getDeductAmount().signum() > 0)
        {
            balanceService.change(settlement.getMemberId(), ICraftBalanceService.BIZ_SETTLE_REVOKE, settlement.getSettleNo(),
                    settlement.getDeductPrincipal(), settlement.getDeductGift(), settlement.getDeductRebate(), "撤销结算退回", username, value, false);
        }
        boolean couponRestored = couponService.restoreFromSettlement(settlement.getMemberCouponId(), settlement.getSettleNo(), username);
        inviteService.onSettleRevoked(settlement, username);
        if (settlement.getMemberId() != null)
        {
            String msg = "消费单 " + settlement.getSettleNo() + " 已撤销，积分与扣款已按原路退回" + (couponRestored ? "，已核销的优惠券已退回" : "");
            messageService.notify(settlement.getMemberId(), CraftMessage.POINTS, "结算已撤销", msg, "/pages/records/records");
        }
    }

    /** 开台结算通知（PRD 7.12）：站内消息，内容不含手机号 */
    private void notifySettled(CraftSettlement settlement, String username)
    {
        String channel = CHANNEL_LABELS.getOrDefault(settlement.getPayChannel(), settlement.getPayChannel());
        String packageName = settlement.getItems() == null || settlement.getItems().isEmpty() ? "无套餐"
                : String.join("、", settlement.getItems().stream().map(CraftSettlementItem::getPackageName).toList());
        StringBuilder text = new StringBuilder();
        text.append(packageName).append("，渠道 ").append(channel);
        if (settlement.getCouponDiscount() != null && settlement.getCouponDiscount().signum() > 0)
        {
            text.append("，用券抵扣 ").append(settlement.getCouponDiscount().setScale(2, RoundingMode.HALF_UP).toPlainString()).append(" 元");
        }
        if (settlement.getDeductAmount() != null && settlement.getDeductAmount().signum() > 0)
        {
            text.append("，扣余额 ").append(settlement.getDeductAmount().setScale(2, RoundingMode.HALF_UP).toPlainString()).append(" 元");
        }
        if (settlement.getCashAmount() != null && settlement.getCashAmount().signum() > 0)
        {
            text.append("，现场补差 ").append(settlement.getCashAmount().setScale(2, RoundingMode.HALF_UP).toPlainString()).append(" 元");
        }
        text.append(settlement.getPoints() > 0 ? "，获得 " + settlement.getPoints() + " 积分"
                : settlement.getNoScoreReason() != null && !settlement.getNoScoreReason().isEmpty() ? "，" + settlement.getNoScoreReason() : "");
        messageService.notify(settlement.getMemberId(), CraftMessage.POINTS, "到店消费完成", text.toString(), "/pages/records/records");
        Map<String, String> values = new HashMap<>();
        values.put("package", packageName);
        values.put("amount", settlement.getDeductAmount() != null && settlement.getDeductAmount().signum() > 0
                ? settlement.getDeductAmount().setScale(2, RoundingMode.HALF_UP).toPlainString() + "元" : "0.00元");
        values.put("points", String.valueOf(settlement.getPoints()));
        values.put("channel", channel);
        values.put("time", DateUtils.parseDateToStr("yyyy-MM-dd HH:mm", settlement.getCloseTime()));
        messageService.subscribe(settlement.getMemberId(), ICraftMessageService.SCENE_SETTLE, "/pages/records/records", values);
    }

    private List<CraftPackage> loadChosenPackages(List<Long> packageIds, String bizType)
    {
        if (packageIds == null || packageIds.isEmpty()) return List.of();
        Set<Long> ids = new LinkedHashSet<>(packageIds);
        ids.remove(null);
        if (ids.isEmpty()) return List.of();
        List<CraftPackage> packages = packageMapper.selectPackageByIds(new ArrayList<>(ids));
        if (packages.size() != ids.size()) throw new ServiceException("所选套餐不存在或已删除");
        for (CraftPackage pkg : packages)
        {
            if (!CraftPackage.STATUS_ON.equals(pkg.getStatus())) throw new ServiceException("套餐「" + pkg.getPackageName() + "」已下架");
            if (!bizType.equals(pkg.getBizType())) throw new ServiceException("套餐「" + pkg.getPackageName() + "」与台位业务类型不符");
        }
        return packages;
    }

    private CraftTableSeat requireSeat(Long seatId)
    {
        CraftTableSeat seat = seatId == null ? null : tableMapper.selectSeatById(seatId);
        if (seat == null) throw new ServiceException("台位不存在");
        return seat;
    }

    private String bizTypeOf(CraftTableSeat seat)
    {
        return CraftPackage.BIZ_NAIL.equals(seat.getBizType()) ? CraftPackage.BIZ_NAIL : CraftPackage.BIZ_BEAD;
    }

    private int actualMinutes(Date openTime, Date closeTime)
    {
        return (int) Math.max(0, (closeTime.getTime() - openTime.getTime()) / 60_000L);
    }

    private Map<String, Object> memberBrief(CraftMember member)
    {
        Map<String, Object> brief = new HashMap<>();
        brief.put("memberId", member.getMemberId());
        brief.put("memberNo", member.getMemberNo());
        brief.put("nickname", member.getNickname());
        brief.put("avatar", member.getAvatar());
        CraftPointsAccount account = pointsService.getAccount(member.getMemberId());
        brief.put("points", account.getAvailable());
        brief.put("balance", balanceService.spendable(balanceService.getAccount(member.getMemberId())));
        brief.put("phoneBound", member.getPhone() != null && !member.getPhone().isEmpty());
        return brief;
    }

    private String packageNames(List<CraftPackage> packages)
    {
        return String.join("、", packages.stream().map(CraftPackage::getPackageName).toList());
    }

    private String newSettleNo()
    {
        return "S" + DateUtils.dateTimeNow(DateUtils.YYYYMMDDHHMMSS) + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }

    private String trim(String value)
    {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
