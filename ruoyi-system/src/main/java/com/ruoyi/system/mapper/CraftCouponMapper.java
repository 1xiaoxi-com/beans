package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.CraftCoupon;
import com.ruoyi.system.domain.CraftMemberCoupon;

public interface CraftCouponMapper
{
    List<CraftCoupon> selectCouponList(CraftCoupon query);
    List<CraftCoupon> selectActiveCoupons();
    CraftCoupon selectCouponById(Long couponId);
    CraftCoupon selectCouponForUpdate(Long couponId);
    int insertCoupon(CraftCoupon coupon);
    int updateCoupon(CraftCoupon coupon);
    int softDeleteCoupon(@Param("couponId") Long couponId, @Param("updateBy") String updateBy);
    int incrementClaimed(Long couponId);

    int countMemberClaimed(@Param("couponId") Long couponId, @Param("memberId") Long memberId);
    int countMemberUsable(@Param("memberId") Long memberId, @Param("now") Date now);
    int insertMemberCoupon(CraftMemberCoupon record);
    List<CraftMemberCoupon> selectMemberCouponList(CraftMemberCoupon query);
    List<CraftMemberCoupon> selectUsableMemberCoupons(@Param("memberId") Long memberId, @Param("bizType") String bizType, @Param("now") Date now);
    CraftMemberCoupon selectMemberCouponByIdForUpdate(Long memberCouponId);
    CraftMemberCoupon selectMemberCouponByCodeForUpdate(String couponCode);
    int markUsed(@Param("memberCouponId") Long memberCouponId, @Param("usedTime") Date usedTime, @Param("verifyBy") String verifyBy, @Param("verifyRemark") String verifyRemark);
    int restoreMemberCoupon(@Param("memberCouponId") Long memberCouponId, @Param("status") String status, @Param("verifyRemark") String verifyRemark);
    int expireOverdue(@Param("now") Date now);
}
