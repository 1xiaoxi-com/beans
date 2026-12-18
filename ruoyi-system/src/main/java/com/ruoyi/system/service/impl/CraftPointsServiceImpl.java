package com.ruoyi.system.service.impl;

import java.util.Date;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.CraftMessage;
import com.ruoyi.system.domain.CraftPointsAccount;
import com.ruoyi.system.domain.CraftPointsLog;
import com.ruoyi.system.mapper.CraftPointsMapper;
import com.ruoyi.system.service.ICraftMessageService;
import com.ruoyi.system.service.ICraftPointsService;

@Service
public class CraftPointsServiceImpl implements ICraftPointsService
{
    @Autowired
    private CraftPointsMapper pointsMapper;

    @Autowired
    private ICraftMessageService messageService;

    @Override
    public CraftPointsAccount getAccount(Long memberId)
    {
        CraftPointsAccount account = pointsMapper.selectAccount(memberId);
        if (account != null) return account;
        CraftPointsAccount empty = new CraftPointsAccount();
        empty.setMemberId(memberId);
        empty.setAvailable(0);
        empty.setFrozen(0);
        empty.setTotalEarned(0);
        empty.setVersion(0);
        return empty;
    }

    /** 必须在调用方事务内执行：积分与业务单据（消费单等）同时成功或同时回滚。 */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public CraftPointsLog changeAvailable(Long memberId, String bizType, String bizNo, int amount, String title, String operator, String remark, boolean allowNegative)
    {
        if (memberId == null || bizType == null || bizNo == null) throw new ServiceException("积分变动参数不完整");
        CraftPointsLog existing = pointsMapper.selectLogByBiz(bizType, bizNo, memberId);
        if (existing != null) return existing;
        pointsMapper.insertAccountIfAbsent(memberId);
        CraftPointsAccount account = pointsMapper.selectAccountForUpdate(memberId);
        int after = account.getAvailable() + amount;
        if (after < 0 && amount < 0 && !allowNegative) throw new ServiceException("可用积分不足");
        int earned = amount > 0 ? amount : 0;
        if (pointsMapper.updateAccount(memberId, amount, 0, earned, account.getVersion()) != 1) throw new ServiceException("积分账户已变化，请重试");
        CraftPointsLog log = new CraftPointsLog();
        log.setMemberId(memberId);
        log.setBizType(bizType);
        log.setBizNo(bizNo);
        log.setChangeAvailable(amount);
        log.setChangeFrozen(0);
        log.setAvailableAfter(after);
        log.setFrozenAfter(account.getFrozen());
        log.setTitle(title);
        log.setOperator(operator);
        log.setRemark(remark);
        log.setCreateTime(new Date());
        pointsMapper.insertLog(log);
        notifyChange(log, amount, 0);
        return log;
    }

    @Override
    public List<CraftPointsLog> selectLogList(CraftPointsLog log) { return pointsMapper.selectLogList(log); }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public CraftPointsLog changeWithFrozen(Long memberId, String bizType, String bizNo, int changeAvailable, int changeFrozen, String title, String operator, String remark)
    {
        if (memberId == null || bizType == null || bizNo == null) throw new ServiceException("积分变动参数不完整");
        CraftPointsLog existing = pointsMapper.selectLogByBiz(bizType, bizNo, memberId);
        if (existing != null) return existing;
        pointsMapper.insertAccountIfAbsent(memberId);
        CraftPointsAccount account = pointsMapper.selectAccountForUpdate(memberId);
        int available = account.getAvailable() + changeAvailable;
        int frozen = account.getFrozen() + changeFrozen;
        if (changeAvailable < 0 && available < 0) throw new ServiceException("可用积分不足");
        if (frozen < 0) throw new ServiceException("冻结积分不足");
        int earned = changeAvailable > 0 && changeFrozen == 0 ? changeAvailable : 0;
        if (pointsMapper.updateAccount(memberId, changeAvailable, changeFrozen, earned, account.getVersion()) != 1) throw new ServiceException("积分账户已变化，请重试");
        CraftPointsLog log = new CraftPointsLog();
        log.setMemberId(memberId);
        log.setBizType(bizType);
        log.setBizNo(bizNo);
        log.setChangeAvailable(changeAvailable);
        log.setChangeFrozen(changeFrozen);
        log.setAvailableAfter(available);
        log.setFrozenAfter(frozen);
        log.setTitle(title);
        log.setOperator(operator);
        log.setRemark(remark);
        log.setCreateTime(new Date());
        pointsMapper.insertLog(log);
        notifyChange(log, changeAvailable, changeFrozen);
        return log;
    }

    /** 积分变动写一条站内消息（PRD 7.12），金额与标题足够说明来由 */
    private void notifyChange(CraftPointsLog log, int available, int frozen)
    {
        if (available == 0 && frozen == 0) return;
        String change = available != 0 ? signed(available) : "冻结 " + signed(-frozen);
        messageService.notify(log.getMemberId(), messageType(log.getBizType()), log.getTitle(), change + " 积分，当前可用 " + log.getAvailableAfter(),
                "/pages/points/points");
    }

    private static String signed(int value) { return (value > 0 ? "+" : "") + value; }

    /** 消息类型：返利、悬赏、兑换各自归类，其余按积分变动 */
    static String messageType(String bizType)
    {
        if (bizType == null) return CraftMessage.POINTS;
        if (bizType.startsWith("REBATE")) return CraftMessage.REBATE;
        if (bizType.startsWith("BOUNTY")) return CraftMessage.BOUNTY;
        if (bizType.startsWith("EXCHANGE")) return CraftMessage.EXCHANGE;
        return CraftMessage.POINTS;
    }
}
