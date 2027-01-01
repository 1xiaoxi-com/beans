package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.system.domain.CraftCoupon;
import com.ruoyi.system.domain.CraftMember;
import com.ruoyi.system.domain.CraftMemberCoupon;
import com.ruoyi.system.domain.CraftMessage;
import com.ruoyi.system.mapper.CraftCouponMapper;
import com.ruoyi.system.mapper.CraftMemberMapper;
import com.ruoyi.system.service.ICraftCouponService;
import com.ruoyi.system.service.ICraftMessageService;

@Service
public class CraftCouponServiceImpl implements ICraftCouponService
{
    private static final Set<String> TYPES = Set.of(CraftCoupon.TYPE_CASH, CraftCoupon.TYPE_DISCOUNT, CraftCoupon.TYPE_EXPERIENCE);
    private static final Set<String> BIZ_TYPES = Set.of("ALL", "BEAD", "NAIL");

    @Autowired
    private CraftCouponMapper couponMapper;

    @Autowired
    private CraftMemberMapper memberMapper;

    @Autowired
    private ICraftMessageService messageService;

    @Override
    public List<CraftCoupon> selectCouponList(CraftCoupon query)
    {
        return couponMapper.selectCouponList(query == null ? new CraftCoupon() : query);
    }

    @Override
    @Transactional
    public CraftCoupon createCoupon(CraftCoupon coupon, String operator)
    {
        validate(coupon);
        coupon.setCreateBy(operator);
        couponMapper.insertCoupon(coupon);
        return couponMapper.selectCouponById(coupon.getCouponId());
    }

    @Override
    @Transactional
    public void updateCoupon(CraftCoupon coupon, String operator)
    {
        if (coupon == null || coupon.getCouponId() == null) throw new ServiceException("优惠券ID不能为空");
        validate(coupon);
        coupon.setUpdateBy(operator);
        if (couponMapper.updateCoupon(coupon) != 1) throw new ServiceException("优惠券不存在");
    }

    @Override
    @Transactional
    public void deleteCoupon(Long couponId, String operator)
    {
        if (couponId == null || couponMapper.softDeleteCoupon(couponId, operator) != 1)
        {
            throw new ServiceException("优惠券不存在");
        }
    }

    @Override
    public List<CraftMemberCoupon> selectMemberCouponList(CraftMemberCoupon query)
    {
        couponMapper.expireOverdue(new Date());
        return couponMapper.selectMemberCouponList(query == null ? new CraftMemberCoupon() : query);
    }

    @Override
    @Transactional
    public CraftMemberCoupon grantToMember(Long couponId, Long memberId, String remark, String operator)
    {
        if (couponId == null || memberId == null) throw new ServiceException("请选择优惠券和目标会员");
        CraftCoupon coupon = couponMapper.selectCouponForUpdate(couponId);
        if (coupon == null) throw new ServiceException("优惠券模板不存在");
        CraftMember member = memberMapper.selectMemberById(memberId);
        if (member == null || CraftMember.STATUS_DISABLED.equals(member.getStatus())) throw new ServiceException("会员不存在或已停用");
        if (couponMapper.incrementClaimed(couponId) != 1) throw new ServiceException("该优惠券库存已领完");
        String note = remark == null || remark.isBlank() ? "门店定向发放（" + operator + "）" : remark.trim();
        CraftMemberCoupon record = issue(coupon, memberId, note);
        messageService.notify(memberId, CraftMessage.BALANCE, "收到新优惠券",
                "门店已为您发放「" + coupon.getName() + "」（券码 " + record.getCouponCode() + "），到店消费可出示核销", "/pages/coupons/coupons");
        return record;
    }

    @Override
    @Transactional
    public CraftMemberCoupon verifyByCode(String couponCode, String remark, String operator)
    {
        String code = couponCode == null ? "" : couponCode.trim().toUpperCase();
        if (code.isEmpty()) throw new ServiceException("请输入优惠券核销码");
        CraftMemberCoupon record = couponMapper.selectMemberCouponByCodeForUpdate(code);
        if (record == null) throw new ServiceException("券码不存在，请核对后重试");
        Date now = new Date();
        if (CraftMemberCoupon.STATUS_USED.equals(record.getStatus())) throw new ServiceException("该优惠券已于 " + DateUtils.parseDateToStr("yyyy-MM-dd HH:mm", record.getUsedTime()) + " 核销");
        if (CraftMemberCoupon.STATUS_EXPIRED.equals(record.getStatus()) || (record.getExpireTime() != null && !record.getExpireTime().after(now)))
        {
            couponMapper.expireOverdue(now);
            throw new ServiceException("该优惠券已过期，无法核销");
        }
        String note = remark == null || remark.isBlank() ? null : remark.trim();
        if (couponMapper.markUsed(record.getMemberCouponId(), now, operator, note) != 1) throw new ServiceException("优惠券状态已变化，请重试");
        messageService.notify(record.getMemberId(), CraftMessage.BALANCE, "优惠券已核销",
                "您的「" + record.getCouponName() + "」（" + code + "）已在门店核销使用", "/pages/coupons/coupons");
        record.setStatus(CraftMemberCoupon.STATUS_USED);
        record.setUsedTime(now);
        record.setVerifyBy(operator);
        return record;
    }

    @Override
    public List<CraftMemberCoupon> listUsableForSettle(Long memberId, String bizType)
    {
        if (memberId == null) return List.of();
        Date now = new Date();
        couponMapper.expireOverdue(now);
        return couponMapper.selectUsableMemberCoupons(memberId, bizType, now);
    }

    @Override
    public CraftMemberCoupon lockAndValidateForSettle(Long memberCouponId, Long memberId, String bizType, BigDecimal orderAmount, Date now)
    {
        if (memberCouponId == null) return null;
        if (memberId == null) throw new ServiceException("使用优惠券必须关联会员");
        CraftMemberCoupon record = couponMapper.selectMemberCouponByIdForUpdate(memberCouponId);
        if (record == null) throw new ServiceException("所选优惠券不存在");
        if (!memberId.equals(record.getMemberId())) throw new ServiceException("所选优惠券不属于当前结算会员");
        if (CraftMemberCoupon.STATUS_USED.equals(record.getStatus())) throw new ServiceException("该优惠券已被核销，请刷新后重试");
        if (CraftMemberCoupon.STATUS_EXPIRED.equals(record.getStatus()) || (record.getExpireTime() != null && !record.getExpireTime().after(now)))
        {
            couponMapper.expireOverdue(now);
            throw new ServiceException("该优惠券已过期，无法使用");
        }
        String couponBiz = record.getBizType() == null ? "ALL" : record.getBizType();
        if (!"ALL".equals(couponBiz) && !couponBiz.equals(bizType))
        {
            throw new ServiceException("该优惠券仅限" + ("NAIL".equals(couponBiz) ? "美甲" : "拼豆") + "业务使用");
        }
        BigDecimal min = record.getMinAmount() == null ? BigDecimal.ZERO : record.getMinAmount();
        if (orderAmount == null || orderAmount.compareTo(min) < 0)
        {
            throw new ServiceException("该优惠券需满 ¥" + min.setScale(2, RoundingMode.HALF_UP) + " 才可使用");
        }
        return record;
    }

    @Override
    public BigDecimal calculateDiscount(CraftMemberCoupon coupon, BigDecimal orderAmount)
    {
        if (coupon == null || orderAmount == null || orderAmount.signum() <= 0) return BigDecimal.ZERO;
        BigDecimal discount;
        if (CraftCoupon.TYPE_DISCOUNT.equals(coupon.getType()))
        {
            BigDecimal rate = coupon.getDiscountRate();
            if (rate == null || rate.compareTo(BigDecimal.ONE) < 0 || rate.compareTo(BigDecimal.TEN) >= 0) return BigDecimal.ZERO;
            BigDecimal payable = orderAmount.multiply(rate).divide(BigDecimal.TEN, 2, RoundingMode.HALF_UP);
            discount = orderAmount.subtract(payable);
        }
        else
        {
            discount = coupon.getDiscountAmount() == null ? BigDecimal.ZERO : coupon.getDiscountAmount().setScale(2, RoundingMode.HALF_UP);
        }
        if (discount.signum() < 0) return BigDecimal.ZERO;
        if (discount.compareTo(orderAmount) > 0) return orderAmount.setScale(2, RoundingMode.HALF_UP);
        return discount.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public void markUsedForSettlement(CraftMemberCoupon coupon, String settleNo, Date usedTime, String operator)
    {
        if (coupon == null) return;
        String remark = "开台结算核销 · " + settleNo;
        if (couponMapper.markUsed(coupon.getMemberCouponId(), usedTime, operator, remark) != 1)
        {
            throw new ServiceException("优惠券状态已变化，请刷新重试");
        }
    }

    @Override
    public boolean restoreFromSettlement(Long memberCouponId, String settleNo, String operator)
    {
        if (memberCouponId == null) return false;
        CraftMemberCoupon record = couponMapper.selectMemberCouponByIdForUpdate(memberCouponId);
        if (record == null || !CraftMemberCoupon.STATUS_USED.equals(record.getStatus())) return false;
        Date now = new Date();
        boolean stillValid = record.getExpireTime() == null || record.getExpireTime().after(now);
        String targetStatus = stillValid ? CraftMemberCoupon.STATUS_UNUSED : CraftMemberCoupon.STATUS_EXPIRED;
        String note = (stillValid ? "结算撤销退回 · " : "结算撤销退回（已过期） · ") + settleNo;
        return couponMapper.restoreMemberCoupon(memberCouponId, targetStatus, note) == 1;
    }

    @Override
    public List<Map<String, Object>> center(Long memberId)
    {
        List<Map<String, Object>> result = new ArrayList<>();
        for (CraftCoupon c : couponMapper.selectActiveCoupons())
        {
            int claimed = memberId == null ? 0 : couponMapper.countMemberClaimed(c.getCouponId(), memberId);
            boolean hasStock = c.getTotalStock() == null || c.getTotalStock() == 0 || c.getClaimedCount() < c.getTotalStock();
            boolean underLimit = c.getPerLimit() == null || c.getPerLimit() <= 0 || claimed < c.getPerLimit();
            Map<String, Object> item = new HashMap<>();
            item.put("id", c.getCouponId());
            item.put("name", c.getName());
            item.put("type", c.getType());
            item.put("bizType", c.getBizType());
            item.put("discountAmount", c.getDiscountAmount());
            item.put("discountRate", c.getDiscountRate());
            item.put("minAmount", c.getMinAmount());
            item.put("validDays", c.getValidDays());
            item.put("totalStock", c.getTotalStock());
            item.put("claimedCount", c.getClaimedCount());
            item.put("perLimit", c.getPerLimit());
            item.put("remark", c.getRemark());
            item.put("myClaimed", claimed);
            item.put("soldOut", !hasStock);
            item.put("canClaim", hasStock && underLimit);
            result.add(item);
        }
        return result;
    }

    @Override
    @Transactional
    public CraftMemberCoupon claim(Long memberId, Long couponId)
    {
        if (couponId == null) throw new ServiceException("请选择优惠券");
        CraftMember member = memberMapper.selectMemberById(memberId);
        if (member == null || CraftMember.STATUS_DISABLED.equals(member.getStatus())) throw new ServiceException("会员不存在或已停用");
        CraftCoupon coupon = couponMapper.selectCouponForUpdate(couponId);
        if (coupon == null || !"0".equals(coupon.getStatus())) throw new ServiceException("该优惠券已下架或不存在");
        int claimed = couponMapper.countMemberClaimed(couponId, memberId);
        if (coupon.getPerLimit() != null && coupon.getPerLimit() > 0 && claimed >= coupon.getPerLimit())
        {
            throw new ServiceException("该优惠券每人限领 " + coupon.getPerLimit() + " 张");
        }
        if (couponMapper.incrementClaimed(couponId) != 1) throw new ServiceException("来晚一步，优惠券已领完");
        return issue(coupon, memberId, "小程序自助领取");
    }

    @Override
    public List<CraftMemberCoupon> mine(Long memberId, String status)
    {
        couponMapper.expireOverdue(new Date());
        CraftMemberCoupon query = new CraftMemberCoupon();
        query.setMemberId(memberId);
        query.setStatus(status);
        return couponMapper.selectMemberCouponList(query);
    }

    @Override
    public int countUsable(Long memberId)
    {
        if (memberId == null) return 0;
        return couponMapper.countMemberUsable(memberId, new Date());
    }

    private CraftMemberCoupon issue(CraftCoupon coupon, Long memberId, String remark)
    {
        Date now = new Date();
        int days = coupon.getValidDays() == null || coupon.getValidDays() < 1 ? 30 : coupon.getValidDays();
        Date expire = new Date(now.getTime() + days * 86_400_000L);
        String code = "CPN" + DateUtils.dateTimeNow("yyMMddHHmm") + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
        CraftMemberCoupon record = new CraftMemberCoupon();
        record.setCouponId(coupon.getCouponId());
        record.setMemberId(memberId);
        record.setCouponCode(code);
        record.setCouponName(coupon.getName());
        record.setType(coupon.getType());
        record.setBizType(coupon.getBizType());
        record.setDiscountAmount(coupon.getDiscountAmount());
        record.setDiscountRate(coupon.getDiscountRate());
        record.setMinAmount(coupon.getMinAmount());
        record.setStatus(CraftMemberCoupon.STATUS_UNUSED);
        record.setClaimTime(now);
        record.setExpireTime(expire);
        record.setVerifyRemark(remark);
        couponMapper.insertMemberCoupon(record);
        return record;
    }

    private void validate(CraftCoupon c)
    {
        if (c == null || c.getName() == null || c.getName().isBlank()) throw new ServiceException("请填写优惠券名称");
        c.setName(c.getName().trim().length() > 60 ? c.getName().trim().substring(0, 60) : c.getName().trim());
        if (c.getType() == null || !TYPES.contains(c.getType())) c.setType(CraftCoupon.TYPE_CASH);
        if (c.getBizType() == null || !BIZ_TYPES.contains(c.getBizType())) c.setBizType("ALL");
        if (c.getMinAmount() == null || c.getMinAmount().signum() < 0) c.setMinAmount(BigDecimal.ZERO);
        if (CraftCoupon.TYPE_DISCOUNT.equals(c.getType()))
        {
            if (c.getDiscountRate() == null || c.getDiscountRate().compareTo(BigDecimal.ONE) < 0 || c.getDiscountRate().compareTo(BigDecimal.TEN) >= 0)
            {
                throw new ServiceException("折扣券请填写 1.0 至 9.9 之间的折扣（如 8.5 表示 8.5 折）");
            }
            c.setDiscountAmount(BigDecimal.ZERO);
        }
        else
        {
            if (c.getDiscountAmount() == null || c.getDiscountAmount().signum() <= 0) throw new ServiceException("请填写大于 0 的立减/抵扣金额");
            c.setDiscountRate(null);
        }
        if (c.getValidDays() == null || c.getValidDays() < 1 || c.getValidDays() > 3650) c.setValidDays(30);
        if (c.getTotalStock() == null || c.getTotalStock() < 0) c.setTotalStock(0);
        if (c.getPerLimit() == null || c.getPerLimit() < 1) c.setPerLimit(1);
        if (!"0".equals(c.getStatus()) && !"1".equals(c.getStatus())) c.setStatus("0");
    }
}
