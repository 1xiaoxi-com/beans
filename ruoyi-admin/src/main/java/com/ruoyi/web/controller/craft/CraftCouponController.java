package com.ruoyi.web.controller.craft;

import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.CraftCoupon;
import com.ruoyi.system.domain.CraftMemberCoupon;
import com.ruoyi.system.service.ICraftCouponService;

@RestController
@RequestMapping("/craft/coupon")
public class CraftCouponController extends BaseController
{
    @Autowired
    private ICraftCouponService couponService;

    @PreAuthorize("@ss.hasPermi('craft:coupon:list')")
    @GetMapping("/list")
    public TableDataInfo list(CraftCoupon query)
    {
        startPage();
        return getDataTable(couponService.selectCouponList(query));
    }

    @PreAuthorize("@ss.hasPermi('craft:coupon:edit')")
    @Log(title = "优惠券模板", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody CraftCoupon coupon)
    {
        return success(couponService.createCoupon(coupon, getUsername()));
    }

    @PreAuthorize("@ss.hasPermi('craft:coupon:edit')")
    @Log(title = "优惠券模板", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody CraftCoupon coupon)
    {
        couponService.updateCoupon(coupon, getUsername());
        return success();
    }

    @PreAuthorize("@ss.hasPermi('craft:coupon:edit')")
    @Log(title = "优惠券模板", businessType = BusinessType.DELETE)
    @DeleteMapping("/{couponId}")
    public AjaxResult remove(@PathVariable Long couponId)
    {
        couponService.deleteCoupon(couponId, getUsername());
        return success();
    }

    @PreAuthorize("@ss.hasPermi('craft:coupon:list')")
    @GetMapping("/records")
    public TableDataInfo records(CraftMemberCoupon query)
    {
        startPage();
        return getDataTable(couponService.selectMemberCouponList(query));
    }

    /** 门店定向发券给指定会员 */
    @PreAuthorize("@ss.hasPermi('craft:coupon:edit')")
    @Log(title = "优惠券定向发放", businessType = BusinessType.INSERT)
    @PostMapping("/grant")
    public AjaxResult grant(@RequestBody Map<String, Object> body)
    {
        Long couponId = body.get("couponId") == null ? null : Long.valueOf(String.valueOf(body.get("couponId")));
        Long memberId = body.get("memberId") == null ? null : Long.valueOf(String.valueOf(body.get("memberId")));
        String remark = body.get("remark") == null ? null : String.valueOf(body.get("remark"));
        return success(couponService.grantToMember(couponId, memberId, remark, getUsername()));
    }

    /** 开台结算窗口拉取指定会员可用优惠券 */
    @PreAuthorize("@ss.hasAnyPermi('craft:table:close,craft:table:list,craft:coupon:list')")
    @GetMapping("/usable")
    public AjaxResult usable(Long memberId, String bizType)
    {
        return success(couponService.listUsableForSettle(memberId, bizType));
    }

    /** 门店输入券码核销 */
    @PreAuthorize("@ss.hasPermi('craft:coupon:edit')")
    @Log(title = "优惠券核销", businessType = BusinessType.UPDATE)
    @PostMapping("/verify")
    public AjaxResult verify(@RequestBody Map<String, String> body)
    {
        return success(couponService.verifyByCode(body == null ? null : body.get("couponCode"), body == null ? null : body.get("remark"), getUsername()));
    }
}
