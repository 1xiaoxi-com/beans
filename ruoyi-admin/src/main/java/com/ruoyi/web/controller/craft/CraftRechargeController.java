package com.ruoyi.web.controller.craft;

import java.util.Map;
import jakarta.servlet.http.HttpServletResponse;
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
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.system.domain.CraftRechargeOrder;
import com.ruoyi.system.domain.CraftRechargePackage;
import com.ruoyi.system.service.ICraftRechargeService;

/** 充值套餐、充值订单、协议 */
@RestController
@RequestMapping("/craft/recharge")
public class CraftRechargeController extends BaseController
{
    @Autowired
    private ICraftRechargeService rechargeService;

    @PreAuthorize("@ss.hasPermi('craft:recharge:list')")
    @GetMapping("/package/list")
    public TableDataInfo packageList(CraftRechargePackage pkg) { startPage(); return getDataTable(rechargeService.selectPackageList(pkg)); }

    @PreAuthorize("@ss.hasPermi('craft:recharge:add')")
    @Log(title = "充值套餐", businessType = BusinessType.INSERT)
    @PostMapping("/package")
    public AjaxResult addPackage(@RequestBody CraftRechargePackage pkg) { pkg.setCreateBy(getUsername()); return toAjax(rechargeService.insertPackage(pkg)); }

    @PreAuthorize("@ss.hasPermi('craft:recharge:edit')")
    @Log(title = "充值套餐", businessType = BusinessType.UPDATE)
    @PutMapping("/package")
    public AjaxResult editPackage(@RequestBody CraftRechargePackage pkg) { pkg.setUpdateBy(getUsername()); return toAjax(rechargeService.updatePackage(pkg)); }

    @PreAuthorize("@ss.hasPermi('craft:recharge:remove')")
    @Log(title = "充值套餐", businessType = BusinessType.DELETE)
    @DeleteMapping("/package/{packageIds}")
    public AjaxResult removePackage(@PathVariable Long[] packageIds) { return toAjax(rechargeService.deletePackageByIds(packageIds)); }

    @PreAuthorize("@ss.hasPermi('craft:recharge:list')")
    @GetMapping("/order/list")
    public TableDataInfo orderList(CraftRechargeOrder order) { startPage(); return getDataTable(rechargeService.selectOrderList(order)); }

    @PreAuthorize("@ss.hasPermi('craft:recharge:list')")
    @Log(title = "充值订单导出", businessType = BusinessType.EXPORT)
    @PostMapping("/order/export")
    public void exportOrders(HttpServletResponse response, CraftRechargeOrder order)
    {
        new ExcelUtil<>(CraftRechargeOrder.class).exportExcel(response, rechargeService.selectOrderList(order), "充值订单");
    }

    @PreAuthorize("@ss.hasPermi('craft:recharge:add')")
    @Log(title = "门店线下代充", businessType = BusinessType.INSERT)
    @PostMapping("/offline")
    public AjaxResult offlineRecharge(@RequestBody Map<String, Object> body)
    {
        Long memberId = body.get("memberId") == null ? null : Long.valueOf(String.valueOf(body.get("memberId")));
        Long packageId = body.get("packageId") == null ? null : Long.valueOf(String.valueOf(body.get("packageId")));
        String payMethod = body.get("payMethod") == null ? null : String.valueOf(body.get("payMethod"));
        String remark = body.get("remark") == null ? null : String.valueOf(body.get("remark"));
        return success(rechargeService.offlineRecharge(memberId, packageId, payMethod, remark, getUsername()));
    }

    @PreAuthorize("@ss.hasPermi('craft:agreement:list')")
    @GetMapping("/agreement")
    public AjaxResult agreements() { return success(rechargeService.selectAgreements()); }

    @PreAuthorize("@ss.hasPermi('craft:agreement:edit')")
    @Log(title = "协议", businessType = BusinessType.UPDATE)
    @PutMapping("/agreement/{code}")
    public AjaxResult updateAgreement(@PathVariable String code, @RequestBody Map<String, String> body)
    {
        rechargeService.updateAgreement(code, body.get("content"), getUsername());
        return success();
    }
}
