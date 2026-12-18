package com.ruoyi.quartz.task;

import java.util.Date;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.ruoyi.system.service.ICraftBookingService;
import com.ruoyi.system.service.ICraftBountyService;
import com.ruoyi.system.service.ICraftExchangeService;
import com.ruoyi.system.service.ICraftHonorService;
import com.ruoyi.system.service.ICraftRechargeService;
import com.ruoyi.system.service.ICraftWithdrawService;

/**
 * 门店业务定时任务，在「系统监控 → 定时任务」中配置（PRD 11 节）。
 * 调用目标如 craftTask.expireBounties()，Bean 必须位于 com.ruoyi.quartz.task 包（若依调用白名单）。
 */
@Component("craftTask")
public class CraftTask
{
    private static final Logger log = LoggerFactory.getLogger(CraftTask.class);

    @Autowired
    private ICraftBountyService bountyService;

    @Autowired
    private ICraftHonorService honorService;

    @Autowired
    private ICraftExchangeService exchangeService;

    @Autowired
    private ICraftRechargeService rechargeService;

    @Autowired
    private ICraftWithdrawService withdrawService;

    @Autowired
    private ICraftBookingService bookingService;

    /** 待审核、待接单的悬赏超过截止时间，退回冻结积分 */
    public void expireBounties()
    {
        int count = bountyService.expire(new Date());
        if (count > 0) log.info("悬赏过期退回 {} 个", count);
    }

    /** 成品寄存超过自动确认天数且未申诉的悬赏，自动完成结算 */
    public void autoConfirmBounties()
    {
        int count = bountyService.autoConfirm(new Date());
        if (count > 0) log.info("悬赏自动确认 {} 个", count);
    }

    /** 制作中的悬赏超过截止时间还没有寄存到店，提醒发布人和接单人，每个截止时间只提醒一次（PRD 7.7.4） */
    public void remindOverdueBounties()
    {
        int count = bountyService.remindOverdue(new Date());
        if (count > 0) log.info("悬赏超期提醒 {} 个", count);
    }

    /** 结算上月月榜（季度首月同时结算上季季榜），已结算的周期跳过 */
    public void settleRanks()
    {
        int count = honorService.settlePreviousPeriods(new Date(), "system");
        log.info("榜单结算完成，上榜 {} 人次", count);
    }

    /** 超过支付有效期仍未支付的充值订单：先向微信查单，已支付则补单入账，否则关单；微信支付未开通时不做任何事 */
    public void closeExpiredRecharges()
    {
        int count = rechargeService.closeExpired();
        if (count > 0) log.info("充值订单超时关闭 {} 个", count);
    }

    /** 退款中超过 2 分钟的提现明细：向微信查退款单，补上丢失的退款回调；微信支付未开通时不做任何事 */
    public void syncWithdrawRefunds()
    {
        int count = withdrawService.syncRefunds();
        if (count > 0) log.info("提现退款补查确定结果 {} 笔", count);
    }

    /** 兑换单超过领取截止时间，取消并退回积分、回补库存（PRD 7.9） */
    public void expireExchanges()
    {
        int count = exchangeService.expire(new Date());
        if (count > 0) log.info("兑换单超时取消 {} 个", count);
    }

    /** 兑换单领取截止前提醒，每单只提醒一次 */
    public void remindExchanges()
    {
        int count = exchangeService.remind(new Date());
        if (count > 0) log.info("兑换到期提醒 {} 个", count);
    }

    /** 过期的荣誉称号、指定称号取消佩戴 */
    public void expireTitles()
    {
        honorService.expireTitles(new Date());
    }

    /** 过了预约时段仍未到店的拼豆预约、未电话确认的美甲意向，标记为已过期（PRD 7.10） */
    public void expireBookings()
    {
        int count = bookingService.expire(new Date());
        if (count > 0) log.info("预约过期处理 {} 条", count);
    }
}
