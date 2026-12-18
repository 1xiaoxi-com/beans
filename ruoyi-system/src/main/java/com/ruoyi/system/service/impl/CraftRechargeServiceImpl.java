package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.system.domain.CraftAgreement;
import com.ruoyi.system.domain.CraftMember;
import com.ruoyi.system.domain.CraftRechargeOrder;
import com.ruoyi.system.domain.CraftRechargePackage;
import com.ruoyi.system.mapper.CraftMemberMapper;
import com.ruoyi.system.mapper.CraftRechargeMapper;
import com.ruoyi.system.mapper.CraftWithdrawMapper;
import com.ruoyi.system.service.ICraftBalanceService;
import com.ruoyi.system.service.ICraftPayGateway;
import com.ruoyi.system.service.ICraftPointsService;
import com.ruoyi.system.service.ICraftRechargeService;

@Service
public class CraftRechargeServiceImpl implements ICraftRechargeService
{
    private static final Logger log = LoggerFactory.getLogger(CraftRechargeServiceImpl.class);

    private static final int AGREEMENT_MAX_LENGTH = 20000;

    private static final String BIZ_RECHARGE = "RECHARGE";

    @Autowired
    private CraftRechargeMapper rechargeMapper;

    @Autowired
    private CraftWithdrawMapper withdrawMapper;

    @Autowired
    private CraftMemberMapper memberMapper;

    @Autowired
    private ICraftBalanceService balanceService;

    @Autowired
    private ICraftPointsService pointsService;

    @Autowired
    private ICraftPayGateway payGateway;

    /** 通过代理调用自身，入账始终在独立事务里执行 */
    @Lazy
    @Autowired
    private ICraftRechargeService self;

    @Override public List<CraftRechargePackage> selectPackageList(CraftRechargePackage pkg) { return rechargeMapper.selectPackageList(pkg); }
    @Override public CraftRechargePackage selectPackageById(Long packageId) { return rechargeMapper.selectPackageById(packageId); }
    @Override public List<CraftRechargePackage> selectActivePackages() { return rechargeMapper.selectActivePackages(new Date()); }
    @Override public List<CraftRechargeOrder> selectOrderList(CraftRechargeOrder order) { return rechargeMapper.selectOrderList(order); }

    @Override
    public int insertPackage(CraftRechargePackage pkg)
    {
        validate(pkg);
        pkg.setCreateTime(new Date());
        return rechargeMapper.insertPackage(pkg);
    }

    @Override
    public int updatePackage(CraftRechargePackage pkg)
    {
        if (pkg.getPackageId() == null || rechargeMapper.selectPackageById(pkg.getPackageId()) == null) throw new ServiceException("充值套餐不存在");
        validate(pkg);
        pkg.setUpdateTime(new Date());
        return rechargeMapper.updatePackage(pkg);
    }

    @Override
    public int deletePackageByIds(Long[] packageIds)
    {
        if (packageIds == null || packageIds.length == 0) throw new ServiceException("请选择充值套餐");
        // 软删除：充值订单保存的是套餐快照
        return rechargeMapper.deletePackageByIds(packageIds);
    }

    // ===== 微信支付充值 =====

    @Override
    public boolean payEnabled() { return payGateway.isEnabled(); }

    @Override
    public Map<String, Object> createOrder(Long memberId, Long packageId)
    {
        if (!payGateway.isEnabled()) throw new ServiceException("在线充值暂未开放，请到店充值");
        CraftMember member = memberMapper.selectMemberById(memberId);
        if (member == null || CraftMember.STATUS_DISABLED.equals(member.getStatus())) throw new ServiceException("会员不存在或已停用");
        // 充值前必须绑定手机号（PRD 7.1 第 3 条）
        if (member.getPhone() == null || member.getPhone().isEmpty()) throw new ServiceException("充值前请先绑定手机号");
        if (member.getOpenid() == null || member.getOpenid().isEmpty()) throw new ServiceException("账号信息异常，请重新登录");
        CraftRechargePackage pkg = packageId == null ? null : rechargeMapper.selectPackageById(packageId);
        Date now = new Date();
        // 金额和赠送一律取服务端套餐，不信任前端
        if (pkg == null || !"0".equals(pkg.getStatus())
                || (pkg.getStartTime() != null && pkg.getStartTime().after(now))
                || (pkg.getEndTime() != null && !pkg.getEndTime().after(now))) throw new ServiceException("该充值套餐已下架或不在活动时间内");

        CraftRechargeOrder order = new CraftRechargeOrder();
        order.setOrderNo("C" + DateUtils.dateTimeNow(DateUtils.YYYYMMDDHHMMSS) + String.format("%04d", ThreadLocalRandom.current().nextInt(10000)));
        order.setMemberId(memberId);
        order.setPackageId(pkg.getPackageId());
        order.setAmount(pkg.getAmount());
        order.setGiftAmount(pkg.getGiftAmount());
        order.setGiftPoints(pkg.getGiftPoints());
        order.setCreateTime(now);
        rechargeMapper.insertOrder(order);
        try
        {
            Map<String, String> pay = payGateway.prepay(member.getOpenid(), order.getOrderNo(), "燃尽了豆储值充值", order.getAmount(), PAY_EXPIRE_MINUTES);
            Map<String, Object> result = new HashMap<>(pay);
            result.put("orderNo", order.getOrderNo());
            return result;
        }
        catch (RuntimeException e)
        {
            // 下单失败：订单直接关闭，不留待支付垃圾单
            rechargeMapper.closeOrder(order.getOrderId(), new Date());
            throw e;
        }
    }

    @Override
    public CraftRechargeOrder queryOrder(Long memberId, String orderNo)
    {
        CraftRechargeOrder order = orderNo == null ? null : rechargeMapper.selectOrderByNo(orderNo);
        if (order == null || !order.getMemberId().equals(memberId)) throw new ServiceException("订单不存在");
        if (CraftRechargeOrder.PENDING_STATUS.equals(order.getStatus()) && payGateway.isEnabled())
        {
            // 回调可能丢失或延迟：主动向微信查单，已支付则补单入账
            syncFromGateway(order);
            order = rechargeMapper.selectOrderByNo(orderNo);
        }
        return order;
    }

    @Override
    @Transactional
    public void completePaid(String orderNo, String transactionId, long totalFen, String operator)
    {
        CraftRechargeOrder order = rechargeMapper.selectOrderByNoForUpdate(orderNo);
        if (order == null) throw new ServiceException("订单不存在");
        // 已入账、已关闭的订单直接忽略，回调重复到达只生效一次
        if (!CraftRechargeOrder.PENDING_STATUS.equals(order.getStatus())) return;
        if (order.getAmount().movePointRight(2).longValue() != totalFen) throw new ServiceException("支付金额与订单不一致");
        Date now = new Date();
        if (rechargeMapper.markPaid(order.getOrderId(), transactionId, now) != 1) return;
        // 本金、赠送金入余额账户；业务单号用订单号，流水唯一索引兜底幂等
        balanceService.change(order.getMemberId(), BIZ_RECHARGE, order.getOrderNo(), order.getAmount(), order.getGiftAmount(), null,
                "储值充值", operator, "充值 " + order.getAmount().toPlainString() + " 元，赠送 " + order.getGiftAmount().toPlainString() + " 元", false);
        if (order.getGiftPoints() != null && order.getGiftPoints() > 0)
        {
            pointsService.changeAvailable(order.getMemberId(), BIZ_RECHARGE, order.getOrderNo(), order.getGiftPoints(), "充值赠送积分", operator, null, false);
        }
    }

    @Override
    public void handlePayNotify(Map<String, Object> resource)
    {
        if (resource == null) throw new ServiceException("回调内容为空");
        if (!"SUCCESS".equals(String.valueOf(resource.get("trade_state")))) return;
        String orderNo = String.valueOf(resource.get("out_trade_no"));
        String transactionId = String.valueOf(resource.get("transaction_id"));
        Object amount = resource.get("amount");
        Object total = amount instanceof Map ? ((Map<?, ?>) amount).get("total") : null;
        if (!(total instanceof Number)) throw new ServiceException("回调缺少支付金额");
        self.completePaid(orderNo, transactionId, ((Number) total).longValue(), "wechat");
    }

    @Override
    public int closeExpired()
    {
        if (!payGateway.isEnabled()) return 0;
        // 多留 1 分钟，避开刚到期、回调还在路上的订单
        Date before = new Date(System.currentTimeMillis() - (PAY_EXPIRE_MINUTES + 1) * 60_000L);
        int closed = 0;
        for (CraftRechargeOrder order : rechargeMapper.selectExpiredPending(before))
        {
            try
            {
                if (syncFromGateway(order)) continue;
                // 微信侧也未支付：先关微信单，关不掉说明刚被支付，再查一次补单
                if (!payGateway.close(order.getOrderNo()) && syncFromGateway(order)) continue;
                if (rechargeMapper.closeOrder(order.getOrderId(), new Date()) == 1) closed++;
            }
            catch (Exception e)
            {
                // 单个订单失败不影响其他订单，下次任务重试
                log.warn("关闭超时充值订单失败 orderNo={}: {}", order.getOrderNo(), e.getMessage());
            }
        }
        return closed;
    }

    /** 向微信查单，已支付则入账并返回 true */
    private boolean syncFromGateway(CraftRechargeOrder order)
    {
        Map<String, String> state = payGateway.query(order.getOrderNo());
        if (state == null || !"SUCCESS".equals(state.get("tradeState"))) return false;
        String fen = state.get("totalFen");
        if (fen == null) return false;
        self.completePaid(order.getOrderNo(), state.get("transactionId"), Long.parseLong(fen), "wechat");
        return true;
    }

    // ===== 协议 =====

    @Override public List<CraftAgreement> selectAgreements() { return withdrawMapper.selectAgreements(); }
    @Override public CraftAgreement selectAgreement(String code) { return withdrawMapper.selectAgreement(code); }

    @Override
    public void updateAgreement(String code, String content, String operator)
    {
        CraftAgreement agreement = withdrawMapper.selectAgreement(code);
        if (agreement == null) throw new ServiceException("协议不存在");
        String value = content == null ? "" : content.trim();
        if (value.isEmpty()) throw new ServiceException("协议正文不能为空");
        if (value.length() > AGREEMENT_MAX_LENGTH) throw new ServiceException("协议正文不能超过 " + AGREEMENT_MAX_LENGTH + " 个字符");
        agreement.setContent(value);
        agreement.setUpdateBy(operator);
        agreement.setUpdateTime(new Date());
        withdrawMapper.updateAgreement(agreement);
    }

    private void validate(CraftRechargePackage pkg)
    {
        if (pkg == null) throw new ServiceException("充值套餐不能为空");
        if (pkg.getAmount() == null || pkg.getAmount().compareTo(BigDecimal.ONE) < 0 || pkg.getAmount().scale() > 2) throw new ServiceException("充值金额至少 1 元，最多两位小数");
        if (pkg.getGiftAmount() == null) pkg.setGiftAmount(BigDecimal.ZERO);
        if (pkg.getGiftAmount().signum() < 0 || pkg.getGiftAmount().scale() > 2) throw new ServiceException("赠送金额必须是不小于 0 的金额，最多两位小数");
        if (pkg.getGiftPoints() == null) pkg.setGiftPoints(0);
        if (pkg.getGiftPoints() < 0) throw new ServiceException("赠送积分不能小于 0");
        if (pkg.getBadge() != null && pkg.getBadge().trim().length() > 20) throw new ServiceException("角标不能超过 20 个字符");
        if (pkg.getStartTime() != null && pkg.getEndTime() != null && !pkg.getEndTime().after(pkg.getStartTime())) throw new ServiceException("活动结束时间必须晚于开始时间");
        if (!"0".equals(pkg.getStatus())) pkg.setStatus("1");
    }
}
