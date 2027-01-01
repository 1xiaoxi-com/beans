package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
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
import com.ruoyi.system.domain.CraftBalanceAccount;
import com.ruoyi.system.domain.CraftMember;
import com.ruoyi.system.domain.CraftMessage;
import com.ruoyi.system.domain.CraftRechargeOrder;
import com.ruoyi.system.domain.CraftWithdraw;
import com.ruoyi.system.domain.CraftWithdrawItem;
import com.ruoyi.system.mapper.CraftBalanceMapper;
import com.ruoyi.system.mapper.CraftMemberMapper;
import com.ruoyi.system.mapper.CraftRechargeMapper;
import com.ruoyi.system.mapper.CraftWithdrawMapper;
import com.ruoyi.system.service.ICraftBalanceService;
import com.ruoyi.system.service.ICraftMessageService;
import com.ruoyi.system.service.ICraftPayGateway;
import com.ruoyi.system.service.ICraftPointsService;
import com.ruoyi.system.service.ICraftRuleService;
import com.ruoyi.system.service.ICraftWithdrawService;

@Service
public class CraftWithdrawServiceImpl implements ICraftWithdrawService
{
    @Autowired
    private CraftWithdrawMapper withdrawMapper;

    @Autowired
    private CraftBalanceMapper balanceMapper;

    @Autowired
    private CraftRechargeMapper rechargeMapper;

    @Autowired
    private CraftMemberMapper memberMapper;

    @Autowired
    private ICraftBalanceService balanceService;

    @Autowired
    private ICraftPointsService pointsService;

    @Autowired
    private ICraftRuleService ruleService;

    @Autowired
    private ICraftPayGateway payGateway;

    @Autowired
    private ICraftMessageService messageService;

    /** 通过代理调用自身，退款结果落库始终在独立事务里执行 */
    @Lazy
    @Autowired
    private ICraftWithdrawService self;

    private static final Logger log = LoggerFactory.getLogger(CraftWithdrawServiceImpl.class);

    /** 退款中超过该时间还没有结果，才向微信补查，避开回调正在路上的明细 */
    private static final long REFUND_SYNC_DELAY_MS = 2 * 60_000L;

    @Override
    public Map<String, Object> preview(Long memberId)
    {
        CraftBalanceAccount account = balanceService.getAccount(memberId);
        BigDecimal withdrawable = balanceService.withdrawable(account);
        int estimatedClawedPoints = estimateClawedPoints(memberId, withdrawable);
        int currentPoints = pointsService.getAccount(memberId).getAvailable();
        Map<String, Object> result = new HashMap<>();
        result.put("principal", account.getPrincipal());
        result.put("giftUsed", BigDecimal.ZERO);
        result.put("rebateDebt", rebateDebt(account));
        result.put("giftForfeit", account.getGift());
        result.put("withdrawable", withdrawable);
        result.put("frozen", account.getWithdrawFrozen());
        result.put("pending", withdrawMapper.countOpenByMember(memberId) > 0);
        result.put("estimatedClawedPoints", estimatedClawedPoints);
        result.put("currentPoints", currentPoints);
        result.put("pointsAfterWithdraw", currentPoints - estimatedClawedPoints);
        return result;
    }

    private int estimateClawedPoints(Long memberId, BigDecimal amount)
    {
        if (amount == null || amount.signum() <= 0) return 0;
        BigDecimal remaining = amount;
        int clawedTotal = 0;
        for (CraftRechargeOrder order : rechargeMapper.selectRefundableOrders(memberId))
        {
            if (remaining.signum() <= 0) break;
            BigDecimal share = remaining.min(order.getAmount().subtract(order.getRefundedAmount()));
            if (share.signum() <= 0) continue;
            int points = order.getGiftPoints() == null || order.getGiftPoints() <= 0 ? 0
                    : BigDecimal.valueOf(order.getGiftPoints()).multiply(share).divide(order.getAmount(), 0, RoundingMode.CEILING).intValue();
            points = Math.min(points, order.getGiftPoints() - order.getClawedPoints());
            clawedTotal += points;
            remaining = remaining.subtract(share);
        }
        return clawedTotal;
    }

    @Override
    @Transactional
    public CraftWithdraw apply(Long memberId)
    {
        CraftMember member = memberMapper.selectMemberById(memberId);
        if (member == null) throw new ServiceException("会员不存在");
        if (member.getPhone() == null || member.getPhone().isEmpty()) throw new ServiceException("申请提现前请先绑定手机号");
        balanceMapper.insertAccountIfAbsent(memberId);
        CraftBalanceAccount account = balanceMapper.selectAccountForUpdate(memberId);
        // 同一会员同时只能有一笔未完成的提现（PRD 7.5.2 第 2 条），账户行锁保证并发申请只有一个成功
        if (withdrawMapper.countOpenByMember(memberId) > 0) throw new ServiceException("已有一笔提现正在处理，请等待完成后再申请");
        BigDecimal amount = balanceService.withdrawable(account);
        if (amount.signum() <= 0) throw new ServiceException("当前没有可提现的本金");
        CraftWithdraw withdraw = new CraftWithdraw();
        withdraw.setWithdrawNo("W" + DateUtils.dateTimeNow(DateUtils.YYYYMMDDHHMMSS) + String.format("%04d", ThreadLocalRandom.current().nextInt(10000)));
        withdraw.setMemberId(memberId);
        withdraw.setPrincipal(account.getPrincipal());
        withdraw.setGiftUsed(BigDecimal.ZERO);
        withdraw.setRebateDebt(rebateDebt(account));
        withdraw.setGiftForfeit(account.getGift());
        withdraw.setAmount(amount);
        withdraw.setApplyTime(new Date());
        withdrawMapper.insertWithdraw(withdraw);
        // 审核期间冻结申请金额，冻结的本金不能消费
        balanceService.changeFrozen(memberId, amount);
        return withdrawMapper.selectWithdrawById(withdraw.getWithdrawId());
    }

    @Override
    @Transactional
    public void cancel(Long memberId, Long withdrawId)
    {
        if (withdrawId == null) throw new ServiceException("提现申请不存在");
        CraftWithdraw withdraw = withdrawMapper.selectWithdrawForUpdate(withdrawId);
        if (withdraw == null || !memberId.equals(withdraw.getMemberId())) throw new ServiceException("提现申请不存在");
        if (withdrawMapper.updateCancelled(withdrawId, new Date()) != 1) throw new ServiceException("仅待审核的提现申请可以撤回");
        balanceService.changeFrozen(memberId, withdraw.getAmount().negate());
        String amtText = withdraw.getAmount().setScale(2, RoundingMode.HALF_UP).toPlainString();
        messageService.notify(memberId, CraftMessage.BALANCE, "已撤回提现申请",
                "提现申请 " + withdraw.getWithdrawNo() + "（¥" + amtText + "）已撤回，冻结本金已解冻可正常使用", "/pages/withdraw/withdraw");
    }

    @Override
    @Transactional
    public void approve(Long withdrawId, String operator)
    {
        CraftWithdraw withdraw = withdrawMapper.selectWithdrawForUpdate(withdrawId);
        if (withdraw == null) throw new ServiceException("提现申请不存在");
        if (!CraftWithdraw.STATUS_PENDING.equals(withdraw.getStatus())) throw new ServiceException("该提现申请不是待审核状态");
        Long memberId = withdraw.getMemberId();
        BigDecimal frozen = withdraw.getAmount();
        CraftBalanceAccount account = balanceMapper.selectAccountForUpdate(memberId);

        // 审核时按最新账户重算：若期间返利被冲回导致欠额，可提现金额按最新值和冻结额取小
        BigDecimal debt = rebateDebt(account);
        BigDecimal amount = balanceService.withdrawable(account).min(frozen);
        if (amount.signum() <= 0) throw new ServiceException("该会员当前已没有可提现的本金，请驳回此申请");
        BigDecimal giftForfeit = account.getGift();

        // 余额结算：本金扣除提现金额及返利金欠额；剩余赠送金清零；返利金欠额清零
        BigDecimal principalChange = amount.add(debt).negate();
        StringBuilder note = new StringBuilder("提现 ").append(amount.setScale(2, RoundingMode.HALF_UP)).append(" 元");
        if (debt.signum() > 0) note.append("，抵扣返利金欠额 ").append(debt.setScale(2, RoundingMode.HALF_UP)).append(" 元");
        if (giftForfeit.signum() > 0) note.append("，清零剩余赠送金 ").append(giftForfeit.setScale(2, RoundingMode.HALF_UP)).append(" 元");
        balanceService.change(memberId, ICraftBalanceService.BIZ_WITHDRAW, withdraw.getWithdrawNo(), principalChange, giftForfeit.negate(), debt,
                "本金提现", operator, note.toString(), false);
        balanceService.settleWithdraw(memberId, frozen);

        // 按支付时间从新到旧分摊到充值订单（PRD 7.5.2 第 4、6 条）
        int refundDays = ruleService.getInt("craft.withdraw.refundDays");
        long refundSince = System.currentTimeMillis() - refundDays * 86_400_000L;
        BigDecimal remaining = amount;
        int clawedTotal = 0;
        List<CraftWithdrawItem> items = new ArrayList<>();
        for (CraftRechargeOrder order : rechargeMapper.selectRefundableOrdersForUpdate(memberId))
        {
            if (remaining.signum() <= 0) break;
            BigDecimal share = remaining.min(order.getAmount().subtract(order.getRefundedAmount()));
            if (share.signum() <= 0) continue;
            // 每笔订单扣回积分 = 赠送积分 × 分摊金额 ÷ 订单实付，向上取整，累计不超过该订单赠送积分
            int points = order.getGiftPoints() == null || order.getGiftPoints() <= 0 ? 0
                    : BigDecimal.valueOf(order.getGiftPoints()).multiply(share).divide(order.getAmount(), 0, RoundingMode.CEILING).intValue();
            points = Math.min(points, order.getGiftPoints() - order.getClawedPoints());
            rechargeMapper.addRefund(order.getOrderId(), share, points);
            CraftWithdrawItem item = new CraftWithdrawItem();
            item.setWithdrawId(withdrawId);
            item.setOrderId(order.getOrderId());
            item.setOrderNo(order.getOrderNo());
            item.setAmount(share);
            item.setClawedPoints(points);
            boolean isWechatPaid = order.getTransactionId() != null && !order.getTransactionId().startsWith("OFFLINE:");
            item.setMethod(isWechatPaid && order.getPayTime() != null && order.getPayTime().getTime() >= refundSince ? CraftWithdrawItem.METHOD_WECHAT : CraftWithdrawItem.METHOD_OFFLINE);
            items.add(item);
            clawedTotal += points;
            remaining = remaining.subtract(share);
        }
        // 没有对应充值订单的本金（如后台录入的线下储值）只能线下转账
        if (remaining.signum() > 0)
        {
            CraftWithdrawItem item = new CraftWithdrawItem();
            item.setWithdrawId(withdrawId);
            item.setAmount(remaining);
            item.setClawedPoints(0);
            item.setMethod(CraftWithdrawItem.METHOD_OFFLINE);
            items.add(item);
        }
        for (CraftWithdrawItem item : items) withdrawMapper.insertItem(item);
        if (clawedTotal > 0)
        {
            // 积分不足时扣为负数，之后获得的积分优先抵扣；积分不折算现金
            pointsService.changeAvailable(memberId, ICraftPointsService.BIZ_WITHDRAW, withdraw.getWithdrawNo(), -clawedTotal, "提现扣回充值赠送积分", operator, null, true);
        }

        withdraw.setAmount(amount);
        withdraw.setGiftUsed(BigDecimal.ZERO);
        withdraw.setRebateDebt(debt);
        withdraw.setGiftForfeit(giftForfeit);
        withdraw.setPrincipal(account.getPrincipal());
        withdraw.setClawedPoints(clawedTotal);
        withdraw.setReviewBy(operator);
        withdraw.setReviewTime(new Date());
        if (withdrawMapper.updateApproved(withdraw) != 1) throw new ServiceException("提现申请状态已变化");
        String amtText = amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
        messageService.notify(memberId, CraftMessage.BALANCE, "提现审核已通过",
                "提现申请 " + withdraw.getWithdrawNo() + " 已通过，预计退回本金 " + amtText + " 元，正在安排原路/线下打款", "/pages/withdraw/withdraw");
        messageService.subscribe(memberId, ICraftMessageService.SCENE_WITHDRAW, "/pages/withdraw/withdraw",
                Map.of("amount", amtText + "元", "status", "审核通过", "time", DateUtils.parseDateToStr("yyyy-MM-dd HH:mm", withdraw.getReviewTime()), "tip", "正在为您安排原路或线下打款"));
    }

    @Override
    @Transactional
    public void reject(Long withdrawId, String reason, String operator)
    {
        String value = reason == null ? "" : reason.trim();
        if (value.isEmpty()) throw new ServiceException("请填写驳回原因");
        CraftWithdraw withdraw = withdrawMapper.selectWithdrawForUpdate(withdrawId);
        if (withdraw == null) throw new ServiceException("提现申请不存在");
        Date now = new Date();
        if (withdrawMapper.updateRejected(withdrawId, operator, now, value) != 1) throw new ServiceException("该提现申请不是待审核状态");
        balanceService.changeFrozen(withdraw.getMemberId(), withdraw.getAmount().negate());
        String amtText = withdraw.getAmount().setScale(2, RoundingMode.HALF_UP).toPlainString();
        messageService.notify(withdraw.getMemberId(), CraftMessage.BALANCE, "提现申请已驳回",
                "提现申请 " + withdraw.getWithdrawNo() + " 已驳回（原因：" + value + "），冻结本金已解冻", "/pages/withdraw/withdraw");
        messageService.subscribe(withdraw.getMemberId(), ICraftMessageService.SCENE_WITHDRAW, "/pages/withdraw/withdraw",
                Map.of("amount", amtText + "元", "status", "已驳回", "time", DateUtils.parseDateToStr("yyyy-MM-dd HH:mm", now), "tip", value));
    }

    @Override
    @Transactional
    public void registerOffline(Long itemId, String transferMethod, String voucher, String operator)
    {
        String methodText = transferMethod == null ? "" : transferMethod.trim();
        if (methodText.isEmpty()) throw new ServiceException("请填写转账方式");
        CraftWithdrawItem item = withdrawMapper.selectItemForUpdate(itemId);
        if (item == null) throw new ServiceException("退款明细不存在");
        CraftWithdraw withdraw = withdrawMapper.selectWithdrawForUpdate(item.getWithdrawId());
        if (!CraftWithdraw.STATUS_PAYING.equals(withdraw.getStatus())) throw new ServiceException("该提现不在打款中");
        if (CraftWithdrawItem.STATUS_SUCCESS.equals(item.getStatus())) throw new ServiceException("该笔已到账");
        // 微信退款处理中，可能随后到账，此时登记线下转账会重复打款
        if (CraftWithdrawItem.STATUS_PROCESSING.equals(item.getStatus())) throw new ServiceException("该笔微信退款处理中，请等待结果后再处理");
        // 原路退回的明细也可以改为线下转账（微信支付接入前只能线下）
        item.setMethod(CraftWithdrawItem.METHOD_OFFLINE);
        item.setStatus(CraftWithdrawItem.STATUS_SUCCESS);
        item.setTransferMethod(methodText.length() > 30 ? methodText.substring(0, 30) : methodText);
        item.setVoucher(voucher == null || voucher.isBlank() ? null : voucher.trim());
        item.setHandleBy(operator);
        item.setHandleTime(new Date());
        withdrawMapper.updateItem(item);
        if (withdrawMapper.countUnfinishedItems(withdraw.getWithdrawId()) == 0) withdrawMapper.updateCompleted(withdraw.getWithdrawId(), new Date());
    }

    // ===== 微信原路退款 =====

    @Override
    public int startRefunds(Long withdrawId)
    {
        CraftWithdraw withdraw = withdrawMapper.selectWithdrawById(withdrawId);
        if (withdraw == null || !CraftWithdraw.STATUS_PAYING.equals(withdraw.getStatus()) || !payGateway.isEnabled()) return 0;
        int started = 0;
        for (CraftWithdrawItem item : withdraw.getItems())
        {
            if (CraftWithdrawItem.METHOD_WECHAT.equals(item.getMethod()) && CraftWithdrawItem.STATUS_PENDING.equals(item.getStatus()) && refundItem(item)) started++;
        }
        return started;
    }

    @Override
    public void retryRefund(Long itemId, String operator)
    {
        CraftWithdrawItem item = withdrawMapper.selectItemForUpdate(itemId);
        if (item == null) throw new ServiceException("退款明细不存在");
        CraftWithdraw withdraw = withdrawMapper.selectWithdrawById(item.getWithdrawId());
        if (withdraw == null || !CraftWithdraw.STATUS_PAYING.equals(withdraw.getStatus())) throw new ServiceException("该提现不在打款中");
        if (!CraftWithdrawItem.METHOD_WECHAT.equals(item.getMethod()) || !CraftWithdrawItem.STATUS_FAILED.equals(item.getStatus())) throw new ServiceException("只有失败的原路退款可以重试");
        if (!payGateway.isEnabled()) throw new ServiceException("微信支付暂未开通");
        if (!refundItem(item)) throw new ServiceException("发起退款失败，请稍后重试，或改为线下转账登记");
        log.info("提现退款重试 itemId={} operator={}", itemId, operator);
    }

    /**
     * 先把退款单号落库并置为退款中，再调微信：调用超时也不会丢单号，补查任务按单号查结果。
     * 返回 false 表示没有发起（订单缺少微信支付单号，或状态已被其他请求改变），明细保持原状，可线下转账。
     */
    private boolean refundItem(CraftWithdrawItem item)
    {
        CraftRechargeOrder order = item.getOrderNo() == null ? null : rechargeMapper.selectOrderByNo(item.getOrderNo());
        if (order == null || order.getTransactionId() == null || order.getTransactionId().isEmpty()) return false;
        String refundNo = "RF" + item.getItemId() + DateUtils.dateTimeNow(DateUtils.YYYYMMDDHHMMSS) + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
        if (withdrawMapper.markRefunding(item.getItemId(), refundNo, new Date()) != 1) return false;
        String status;
        try
        {
            status = payGateway.refund(order.getTransactionId(), refundNo, item.getAmount(), order.getAmount(), "会员提现退款");
        }
        catch (RuntimeException e)
        {
            // 结果未知：保持退款中，等回调或补查任务确认，不改为失败，避免重复退款
            log.warn("提现退款请求异常 refundNo={}: {}", refundNo, e.getMessage());
            return true;
        }
        self.applyRefundResult(refundNo, status);
        return true;
    }

    @Override
    public void handleRefundNotify(Map<String, Object> resource)
    {
        if (resource == null) throw new ServiceException("回调内容为空");
        Object refundNo = resource.get("out_refund_no");
        Object status = resource.get("refund_status");
        if (refundNo == null || status == null) throw new ServiceException("回调缺少退款单号或状态");
        self.applyRefundResult(String.valueOf(refundNo), String.valueOf(status));
    }

    @Override
    @Transactional
    public void applyRefundResult(String refundNo, String wechatStatus)
    {
        if (wechatStatus == null || "PROCESSING".equals(wechatStatus)) return;
        // 加锁顺序与 registerOffline 一致：先明细、后提现单
        CraftWithdrawItem item = withdrawMapper.selectItemByRefundNoForUpdate(refundNo);
        if (item == null) throw new ServiceException("退款单不存在");
        CraftWithdraw withdraw = withdrawMapper.selectWithdrawForUpdate(item.getWithdrawId());
        boolean success = "SUCCESS".equals(wechatStatus);
        String reason = success ? null : (wechatStatus.length() > 100 ? wechatStatus.substring(0, 100) : wechatStatus);
        // 只有退款中的明细才会被更新，回调重复到达、补查与回调并发都只生效一次
        if (withdrawMapper.updateRefundResult(item.getItemId(), success ? CraftWithdrawItem.STATUS_SUCCESS : CraftWithdrawItem.STATUS_FAILED, reason, new Date()) != 1) return;
        if (success && withdrawMapper.countUnfinishedItems(withdraw.getWithdrawId()) == 0) withdrawMapper.updateCompleted(withdraw.getWithdrawId(), new Date());
    }

    @Override
    public int syncRefunds()
    {
        if (!payGateway.isEnabled()) return 0;
        int settled = 0;
        for (CraftWithdrawItem item : withdrawMapper.selectProcessingItems(new Date(System.currentTimeMillis() - REFUND_SYNC_DELAY_MS)))
        {
            try
            {
                String status = payGateway.queryRefund(item.getRefundNo());
                // 查不到不能判定失败（可能只是网络问题），留给下次任务
                if (status == null || "PROCESSING".equals(status)) continue;
                self.applyRefundResult(item.getRefundNo(), status);
                settled++;
            }
            catch (Exception e)
            {
                log.warn("补查提现退款失败 refundNo={}: {}", item.getRefundNo(), e.getMessage());
            }
        }
        return settled;
    }

    @Override public List<CraftWithdraw> selectWithdrawList(CraftWithdraw withdraw) { return withdrawMapper.selectWithdrawList(withdraw); }
    @Override public CraftWithdraw selectWithdrawById(Long withdrawId) { return withdrawMapper.selectWithdrawById(withdrawId); }

    private static BigDecimal rebateDebt(CraftBalanceAccount account)
    {
        return account.getRebate().signum() < 0 ? account.getRebate().negate() : BigDecimal.ZERO;
    }
}
