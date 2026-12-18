package com.ruoyi.system.service;

import java.util.Date;
import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.CraftTableBooking;

/**
 * 小程序到店预约（PRD 7.10）。拼豆按人数分配可用拼豆台位（一台一人）；美甲只登记意向时间，门店电话确认。本期不收定金。
 */
public interface ICraftBookingService
{
    String INTENT = "INTENT";
    String CONFIRMED = "CONFIRMED";
    /** 过了预约时段仍未到店（拼豆）或未电话确认（美甲意向） */
    String EXPIRED = "EXPIRED";

    /** 可预约日期与各时段剩余拼豆台位数；date 为空时取第一天 */
    Map<String, Object> options(String date);

    /** 预约：bizType = BEAD 拼豆（people 人）/ NAIL 美甲（可选意向套餐、美甲师、备注）；slot 为 HH:mm-HH:mm */
    Map<String, Object> book(Long memberId, String bizType, String date, String slot, Integer people, Long packageId, Long technicianId, String remark);

    /** 我的预约（按预约组合并） */
    List<Map<String, Object>> mine(Long memberId);

    /** 会员取消：待核销 / 待确认 / 已确认的预约，开始前可取消；同一组一起取消 */
    void cancel(Long memberId, String groupNo);

    /** 后台：确认美甲意向预约（已电话联系，可同时指定/改派美甲师） */
    void confirmIntent(Long bookingId, Long technicianId, String operator);

    /** 后台：取消美甲意向预约 */
    void cancelIntent(Long bookingId, String operator);

    /** 定时任务：过了预约时段仍未到店的拼豆预约、未电话确认的美甲意向，标记为已过期；返回处理条数 */
    int expire(Date now);

    List<CraftTableBooking> selectBookingList(CraftTableBooking query);
}
