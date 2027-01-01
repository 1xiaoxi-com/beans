package com.ruoyi.system.service;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.CraftCoupon;
import com.ruoyi.system.domain.CraftMemberCoupon;

public interface ICraftCouponService
{
    List<CraftCoupon> selectCouponList(CraftCoupon query);
    CraftCoupon createCoupon(CraftCoupon coupon, String operator);
    void updateCoupon(CraftCoupon coupon, String operator);
    void deleteCoupon(Long couponId, String operator);

    List<CraftMemberCoupon> selectMemberCouponList(CraftMemberCoupon query);
    /** 门店定向发券给指定会员（如新客关怀/生日券/沉睡唤醒） */
    CraftMemberCoupon grantToMember(Long couponId, Long memberId, String remark, String operator);
    /** 门店输入券码核销 */
    CraftMemberCoupon verifyByCode(String couponCode, String remark, String operator);

    /** 查询某会员可用于开台结算的未过期优惠券列表 */
    List<CraftMemberCoupon> listUsableForSettle(Long memberId, String bizType);
    /** 在结算事务内锁定并校验所选优惠券（归属、状态、有效期、业务类型、门槛） */
    CraftMemberCoupon lockAndValidateForSettle(Long memberCouponId, Long memberId, String bizType, BigDecimal orderAmount, Date now);
    /** 计算优惠券对指定原价的抵扣金额（2 位小数，0 <= 抵扣 <= 原价） */
    BigDecimal calculateDiscount(CraftMemberCoupon coupon, BigDecimal orderAmount);
    /** 在结算事务内将已锁定的优惠券标记为已核销 */
    void markUsedForSettlement(CraftMemberCoupon coupon, String settleNo, Date usedTime, String operator);
    /** 结算撤销时退回对应优惠券（未过期恢复 UNUSED，已过期标记 EXPIRED） */
    boolean restoreFromSettlement(Long memberCouponId, String settleNo, String operator);

    /** 小程序领券中心：展示所有上架优惠券及当前会员已领情况 */
    List<Map<String, Object>> center(Long memberId);
    /** 小程序会员自助领券 */
    CraftMemberCoupon claim(Long memberId, Long couponId);
    /** 小程序我的优惠券 */
    List<CraftMemberCoupon> mine(Long memberId, String status);
    /** 会员当前可用优惠券数量 */
    int countUsable(Long memberId);
}
