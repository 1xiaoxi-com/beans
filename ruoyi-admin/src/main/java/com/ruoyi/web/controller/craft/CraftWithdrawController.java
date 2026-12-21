package com.ruoyi.web.controller.craft;

import java.util.Map;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.system.domain.CraftWithdraw;
import com.ruoyi.system.service.ICraftWithdrawService;

/** 本金提现审核与打款登记 */
@RestController
@RequestMapping("/craft/withdraw")
public class CraftWithdrawController extends BaseController
{
    private static final Logger log = LoggerFactory.getLogger(CraftWithdrawController.class);

    @Autowired
    private ICraftWithdrawService withdrawService;

    @PreAuthorize("@ss.hasPermi('craft:withdraw:list')")
    @GetMapping("/list")
    public TableDataInfo list(CraftWithdraw withdraw) { startPage(); return getDataTable(withdrawService.selectWithdrawList(withdraw)); }

    @PreAuthorize("@ss.hasPermi('craft:withdraw:list')")
    @Log(title = "提现申请导出", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, CraftWithdraw withdraw)
    {
        new ExcelUtil<>(CraftWithdraw.class).exportExcel(response, withdrawService.selectWithdrawList(withdraw), "提现申请");
    }

    @PreAuthorize("@ss.hasPermi('craft:withdraw:list')")
    @GetMapping("/{withdrawId}")
    public AjaxResult getInfo(@PathVariable Long withdrawId) { return success(withdrawService.selectWithdrawById(withdrawId)); }

    @PreAuthorize("@ss.hasPermi('craft:withdraw:review')")
    @Log(title = "提现审核通过", businessType = BusinessType.UPDATE)
    @PostMapping("/{withdrawId}/approve")
    public AjaxResult approve(@PathVariable Long withdrawId)
    {
        withdrawService.approve(withdrawId, getUsername());
        // 审核事务已提交，再向微信发起原路退款；发起失败不影响审核结果，明细保持待处理，可重试或线下转账
        try
        {
            withdrawService.startRefunds(withdrawId);
        }
        catch (Exception e)
        {
            log.warn("提现通过后发起微信退款异常 withdrawId={}: {}", withdrawId, e.getMessage());
        }
        return success();
    }

    @PreAuthorize("@ss.hasPermi('craft:withdraw:review')")
    @Log(title = "提现驳回", businessType = BusinessType.UPDATE)
    @PostMapping("/{withdrawId}/reject")
    public AjaxResult reject(@PathVariable Long withdrawId, @RequestBody Map<String, String> body) { withdrawService.reject(withdrawId, body.get("reason"), getUsername()); return success(); }

    /** 失败的微信原路退款重新发起 */
    @PreAuthorize("@ss.hasPermi('craft:withdraw:pay')")
    @Log(title = "提现退款重试", businessType = BusinessType.UPDATE)
    @PostMapping("/item/{itemId}/retry")
    public AjaxResult retryRefund(@PathVariable Long itemId)
    {
        withdrawService.retryRefund(itemId, getUsername());
        return success();
    }

    /** 线下转账到账登记 */
    @PreAuthorize("@ss.hasPermi('craft:withdraw:pay')")
    @Log(title = "提现打款登记", businessType = BusinessType.UPDATE)
    @PostMapping("/item/{itemId}/offline")
    public AjaxResult offline(@PathVariable Long itemId, @RequestBody Map<String, String> body)
    {
        withdrawService.registerOffline(itemId, body.get("transferMethod"), body.get("voucher"), getUsername());
        return success();
    }
}
