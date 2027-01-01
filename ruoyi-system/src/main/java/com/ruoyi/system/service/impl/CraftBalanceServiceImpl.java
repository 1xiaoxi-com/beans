package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.CraftBalanceAccount;
import com.ruoyi.system.domain.CraftBalanceLog;
import com.ruoyi.system.domain.CraftMessage;
import com.ruoyi.system.mapper.CraftBalanceMapper;
import com.ruoyi.system.service.ICraftBalanceService;
import com.ruoyi.system.service.ICraftMessageService;

@Service
public class CraftBalanceServiceImpl implements ICraftBalanceService
{
    @Autowired
    private CraftBalanceMapper balanceMapper;

    @Autowired
    private ICraftMessageService messageService;

    @Override
    public CraftBalanceAccount getAccount(Long memberId)
    {
        CraftBalanceAccount account = balanceMapper.selectAccount(memberId);
        if (account != null) return account;
        CraftBalanceAccount empty = new CraftBalanceAccount();
        empty.setMemberId(memberId);
        empty.setPrincipal(BigDecimal.ZERO);
        empty.setGift(BigDecimal.ZERO);
        empty.setRebate(BigDecimal.ZERO);
        empty.setWithdrawFrozen(BigDecimal.ZERO);
        empty.setGiftUsed(BigDecimal.ZERO);
        empty.setVersion(0);
        return empty;
    }

    @Override
    public BigDecimal spendable(CraftBalanceAccount account)
    {
        // 提现审核/打款期间锁定本金与赠送金，仅未冻结的返利金可继续消费
        if (account.getWithdrawFrozen() != null && account.getWithdrawFrozen().signum() > 0)
        {
            return account.getRebate().max(BigDecimal.ZERO);
        }
        return account.getPrincipal().add(account.getGift()).add(account.getRebate()).max(BigDecimal.ZERO);
    }

    /** 必须在调用方事务内执行：扣款与消费单同时成功或同时回滚。 */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public CraftBalanceLog deduct(Long memberId, String bizType, String bizNo, BigDecimal amount, String title, String operator)
    {
        if (amount == null || amount.signum() <= 0) throw new ServiceException("扣款金额必须大于 0");
        CraftBalanceLog existing = balanceMapper.selectLogByBiz(bizType, bizNo, memberId);
        if (existing != null) return existing;
        balanceMapper.insertAccountIfAbsent(memberId);
        CraftBalanceAccount account = balanceMapper.selectAccountForUpdate(memberId);
        BigDecimal fromRebate;
        BigDecimal fromPrincipal;
        BigDecimal fromGift;
        if (account.getWithdrawFrozen() != null && account.getWithdrawFrozen().signum() > 0)
        {
            BigDecimal rebateAvail = account.getRebate().max(BigDecimal.ZERO);
            if (rebateAvail.compareTo(amount) < 0)
            {
                throw new ServiceException("提现审核中，本金与赠送金暂不可消费（当前可用返利金 " + rebateAvail.setScale(2, RoundingMode.HALF_UP) + " 元）");
            }
            fromRebate = amount;
            fromPrincipal = BigDecimal.ZERO;
            fromGift = BigDecimal.ZERO;
        }
        else
        {
            if (spendable(account).compareTo(amount) < 0) throw new ServiceException("余额不足，当前可用余额 " + spendable(account).setScale(2, RoundingMode.HALF_UP) + " 元");
            BigDecimal remaining = amount;
            // 返利金 → 本金 → 赠送金：优先消费返利金与实付本金，最后消费赠送金；提现时直接退剩余本金并清零剩余赠送金，避免历史赠送金累账
            fromRebate = remaining.min(account.getRebate().max(BigDecimal.ZERO));
            remaining = remaining.subtract(fromRebate);
            fromPrincipal = remaining.min(account.getPrincipal().max(BigDecimal.ZERO));
            remaining = remaining.subtract(fromPrincipal);
            fromGift = remaining;
        }
        return write(account, bizType, bizNo, fromPrincipal.negate(), fromGift.negate(), fromRebate.negate(), title, operator, null);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public CraftBalanceLog change(Long memberId, String bizType, String bizNo, BigDecimal principal, BigDecimal gift, BigDecimal rebate,
            String title, String operator, String remark, boolean allowNegativeRebate)
    {
        if (memberId == null || bizType == null || bizNo == null) throw new ServiceException("余额变动参数不完整");
        CraftBalanceLog existing = balanceMapper.selectLogByBiz(bizType, bizNo, memberId);
        if (existing != null) return existing;
        balanceMapper.insertAccountIfAbsent(memberId);
        CraftBalanceAccount account = balanceMapper.selectAccountForUpdate(memberId);
        BigDecimal p = nz(principal), g = nz(gift), r = nz(rebate);
        // 提现扣本金时冻结额随后由 settleWithdraw 解除，只需保证本金不为负；其他业务不能动用冻结中的本金
        BigDecimal floor = BIZ_WITHDRAW.equals(bizType) ? BigDecimal.ZERO : account.getWithdrawFrozen();
        if (account.getPrincipal().add(p).compareTo(floor) < 0) throw new ServiceException("本金不足");
        if (account.getGift().add(g).signum() < 0) throw new ServiceException("赠送金不足");
        if (r.signum() < 0 && account.getRebate().add(r).signum() < 0 && !allowNegativeRebate) throw new ServiceException("返利金不足");
        return write(account, bizType, bizNo, p, g, r, title, operator, remark);
    }

    @Override
    public List<CraftBalanceLog> selectLogList(CraftBalanceLog log) { return balanceMapper.selectLogList(log); }

    @Override
    public BigDecimal withdrawable(CraftBalanceAccount account)
    {
        BigDecimal rebateDebt = account.getRebate().signum() < 0 ? account.getRebate().negate() : BigDecimal.ZERO;
        return account.getPrincipal().subtract(rebateDebt).max(BigDecimal.ZERO);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void changeFrozen(Long memberId, BigDecimal delta)
    {
        balanceMapper.insertAccountIfAbsent(memberId);
        if (balanceMapper.changeFrozen(memberId, delta) != 1) throw new ServiceException("冻结金额超出本金余额");
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void settleWithdraw(Long memberId, BigDecimal frozen)
    {
        if (balanceMapper.settleWithdraw(memberId, frozen) != 1) throw new ServiceException("提现冻结金额已变化");
    }

    private CraftBalanceLog write(CraftBalanceAccount account, String bizType, String bizNo, BigDecimal p, BigDecimal g, BigDecimal r,
            String title, String operator, String remark)
    {
        BigDecimal principalAfter = account.getPrincipal().add(p);
        BigDecimal giftAfter = account.getGift().add(g);
        BigDecimal rebateAfter = account.getRebate().add(r);
        // 消费顺序改为 返利金 → 本金 → 赠送金，不再累计已使用赠送金（始终归零，保留列以兼容历史记录）
        if (balanceMapper.updateAccount(account.getMemberId(), principalAfter, giftAfter, rebateAfter, BigDecimal.ZERO, account.getVersion()) != 1)
        {
            throw new ServiceException("余额账户已变化，请重试");
        }
        CraftBalanceLog log = new CraftBalanceLog();
        log.setMemberId(account.getMemberId());
        log.setBizType(bizType);
        log.setBizNo(bizNo);
        log.setChangePrincipal(p);
        log.setChangeGift(g);
        log.setChangeRebate(r);
        log.setPrincipalAfter(principalAfter);
        log.setGiftAfter(giftAfter);
        log.setRebateAfter(rebateAfter);
        log.setTitle(title);
        log.setOperator(operator);
        log.setRemark(remark);
        log.setCreateTime(new Date());
        balanceMapper.insertLog(log);
        notifyChange(log, p, g, r);
        return log;
    }

    /** 余额变动写一条站内消息（PRD 7.12） */
    private void notifyChange(CraftBalanceLog log, BigDecimal p, BigDecimal g, BigDecimal r)
    {
        BigDecimal total = nz(p).add(nz(g)).add(nz(r));
        if (total.signum() == 0) return;
        String type = log.getBizType() != null && log.getBizType().startsWith("REBATE") ? CraftMessage.REBATE : CraftMessage.BALANCE;
        BigDecimal after = log.getPrincipalAfter().add(log.getGiftAfter()).add(log.getRebateAfter());
        messageService.notify(log.getMemberId(), type, log.getTitle(),
                (total.signum() > 0 ? "+" : "") + total.setScale(2, RoundingMode.HALF_UP).toPlainString() + " 元，当前余额 " + after.setScale(2, RoundingMode.HALF_UP).toPlainString() + " 元",
                "/pages/balance/balance");
    }

    private static BigDecimal nz(BigDecimal value) { return value == null ? BigDecimal.ZERO : value; }
}
