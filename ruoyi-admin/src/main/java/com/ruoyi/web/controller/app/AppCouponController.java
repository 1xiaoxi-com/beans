package com.ruoyi.web.controller.app;

import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.LimitType;
import com.ruoyi.framework.security.context.AppMemberContextHolder;
import com.ruoyi.system.service.ICraftCouponService;

/** 小程序优惠券领券中心与我的优惠券。 */
@RestController
@RequestMapping("/app/coupon")
public class AppCouponController extends BaseController
{
    @Autowired
    private ICraftCouponService couponService;

    @GetMapping("/center")
    public AjaxResult center()
    {
        return success(couponService.center(AppMemberContextHolder.getMemberId()));
    }

    @RateLimiter(key = "app_coupon_claim:", time = 60, count = 15, limitType = LimitType.IP)
    @PostMapping("/{couponId}/claim")
    public AjaxResult claim(@PathVariable Long couponId)
    {
        return success(couponService.claim(AppMemberContextHolder.getMemberId(), couponId));
    }

    @GetMapping("/mine")
    public AjaxResult mine(String status)
    {
        return success(couponService.mine(AppMemberContextHolder.getMemberId(), status));
    }

    @GetMapping("/count")
    public AjaxResult count()
    {
        return success(Map.of("usable", couponService.countUsable(AppMemberContextHolder.getMemberId())));
    }
}
