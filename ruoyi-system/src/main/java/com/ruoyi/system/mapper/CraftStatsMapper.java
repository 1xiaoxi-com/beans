package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;

/**
 * 经营数据统计（PRD 8.7）。时间范围由调用方按门店本地时区算好后传入，
 * 不在 SQL 里用 now() / curdate()（数据库会话时区与门店不一致）。
 */
public interface CraftStatsMapper
{
    /** 结算渠道：按天、按渠道 */
    List<Map<String, Object>> channelDaily(@Param("begin") Date begin, @Param("end") Date end);
    List<Map<String, Object>> channelSummary(@Param("begin") Date begin, @Param("end") Date end);
    /** 经营收支与毛利参考（充值实收、混合补差、非储值参考、提现支出、采购支出） */
    Map<String, Object> profitSummary(@Param("begin") Date begin, @Param("end") Date end);

    /** 套餐匹配：各套餐匹配次数、改选次数 */
    List<Map<String, Object>> packageMatch(@Param("begin") Date begin, @Param("end") Date end);
    /** 改选原因分布 */
    List<Map<String, Object>> changeReasons(@Param("begin") Date begin, @Param("end") Date end);

    /** 会员：按天新增、注册来源分布 */
    List<Map<String, Object>> memberDaily(@Param("begin") Date begin, @Param("end") Date end);
    List<Map<String, Object>> memberSources(@Param("begin") Date begin, @Param("end") Date end);
    Map<String, Object> rechargeSummary(@Param("begin") Date begin, @Param("end") Date end);
    Map<String, Object> consumeSummary(@Param("begin") Date begin, @Param("end") Date end);
    Map<String, Object> withdrawSummary(@Param("begin") Date begin, @Param("end") Date end);
    /** 期末余额：各会员在 end 之前最后一条流水 */
    Map<String, Object> balanceEnd(@Param("end") Date end);

    /** 积分：按业务类型汇总变动、期末余额 */
    List<Map<String, Object>> pointsByType(@Param("begin") Date begin, @Param("end") Date end);
    Map<String, Object> pointsEnd(@Param("end") Date end);

    /** 邀请：注册数、到店转化、返利 */
    Map<String, Object> inviteSummary(@Param("begin") Date begin, @Param("end") Date end);

    /** 悬赏：发布数、完成数、平均完成时长、申诉率 */
    Map<String, Object> bountySummary(@Param("begin") Date begin, @Param("end") Date end);

    /** 工作台：今日开台数、今日储值扣款、今日发放积分、各项待处理 */
    Map<String, Object> workbench(@Param("begin") Date begin, @Param("end") Date end);
}
