package com.ruoyi.system.service;

import java.util.Map;

/**
 * 经营数据（PRD 8.7）。日期为 yyyy-MM-dd，按门店本地日期统计。
 */
public interface ICraftStatsService
{
    /** 结算渠道统计；start / end 为空时默认最近 30 天 */
    Map<String, Object> channel(String start, String end);

    /** 套餐匹配统计、改选原因分布 */
    Map<String, Object> packageMatch(String start, String end);

    /** 会员与储值：新增会员、注册来源、充值、余额消费、提现、期末余额 */
    Map<String, Object> member(String start, String end);

    /** 积分、邀请、悬赏统计 */
    Map<String, Object> points(String start, String end);

    /** 工作台：今日开台、今日储值扣款、今日发放积分、待处理事项 */
    Map<String, Object> workbench();
}
