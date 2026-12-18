package com.ruoyi.web.controller.craft;

import java.util.Date;
import java.util.Map;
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
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.system.domain.CraftBounty;
import com.ruoyi.system.domain.CraftBountyAppeal;
import com.ruoyi.system.service.ICraftBountyService;

/** 悬赏审核、列表、寄存登记、申诉仲裁（PRD 8.6） */
@RestController
@RequestMapping("/craft/bounty")
public class CraftBountyController extends BaseController
{
    @Autowired
    private ICraftBountyService bountyService;

    @PreAuthorize("@ss.hasPermi('craft:bounty:list')")
    @GetMapping("/list")
    public TableDataInfo list(CraftBounty query) { startPage(); return getDataTable(bountyService.selectBountyList(query)); }

    /** 详情：申请、进度、寄存、申诉、评价全部可见 */
    @PreAuthorize("@ss.hasPermi('craft:bounty:list')")
    @GetMapping("/{bountyId}")
    public AjaxResult detail(@PathVariable Long bountyId) { return success(bountyService.detail(bountyId, null)); }

    @PreAuthorize("@ss.hasPermi('craft:bounty:review')")
    @Log(title = "悬赏审核通过", businessType = BusinessType.UPDATE)
    @PostMapping("/{bountyId}/approve")
    public AjaxResult approve(@PathVariable Long bountyId) { bountyService.approve(bountyId, getUsername()); return success(); }

    @PreAuthorize("@ss.hasPermi('craft:bounty:review')")
    @Log(title = "悬赏审核拒绝", businessType = BusinessType.UPDATE)
    @PostMapping("/{bountyId}/reject")
    public AjaxResult reject(@PathVariable Long bountyId, @RequestBody Map<String, String> body) { bountyService.reject(bountyId, body.get("reason"), getUsername()); return success(); }

    @PreAuthorize("@ss.hasPermi('craft:bounty:close')")
    @Log(title = "悬赏强制关闭", businessType = BusinessType.UPDATE)
    @PostMapping("/{bountyId}/close")
    public AjaxResult close(@PathVariable Long bountyId, @RequestBody Map<String, String> body) { bountyService.forceClose(bountyId, body.get("reason"), getUsername()); return success(); }

    /** 寄存登记：先扫会员码识别会员，再登记 kind = PRODUCT_IN / PRODUCT_OUT / MATERIAL_IN / MATERIAL_OUT */
    @PreAuthorize("@ss.hasPermi('craft:bounty:deposit')")
    @Log(title = "悬赏寄存登记", businessType = BusinessType.UPDATE)
    @PostMapping("/{bountyId}/deposit")
    public AjaxResult deposit(@PathVariable Long bountyId, @RequestBody Map<String, String> body)
    {
        bountyService.deposit(bountyId, body.get("kind"), parseLong(body.get("memberId")), body.get("images"), body.get("remark"), getUsername());
        return success();
    }

    /** 当面验收不通过，进入申诉 */
    @PreAuthorize("@ss.hasPermi('craft:bounty:deposit')")
    @Log(title = "悬赏验收不通过", businessType = BusinessType.UPDATE)
    @PostMapping("/{bountyId}/reject-onsite")
    public AjaxResult rejectOnSite(@PathVariable Long bountyId, @RequestBody Map<String, String> body)
    {
        bountyService.rejectOnSite(bountyId, parseLong(body.get("memberId")), body.get("reason"), getUsername());
        return success();
    }

    @PreAuthorize("@ss.hasPermi('craft:bounty:list')")
    @GetMapping("/appeal/list")
    public TableDataInfo appealList(CraftBountyAppeal query) { startPage(); return getDataTable(bountyService.selectAppealList(query)); }

    @PreAuthorize("@ss.hasPermi('craft:bounty:arbitrate')")
    @Log(title = "悬赏仲裁", businessType = BusinessType.UPDATE)
    @PostMapping("/appeal/{appealId}/arbitrate")
    public AjaxResult arbitrate(@PathVariable Long appealId, @RequestBody Map<String, String> body)
    {
        Date deadline = body.get("newDeadline") == null || body.get("newDeadline").isBlank() ? null : DateUtils.parseDate(body.get("newDeadline"));
        Integer takerPoints = body.get("takerPoints") == null || body.get("takerPoints").isBlank() ? null : Integer.valueOf(body.get("takerPoints"));
        bountyService.arbitrate(appealId, body.get("result"), body.get("faultParty"), takerPoints, deadline, body.get("reason"), getUsername());
        return success();
    }

    private static Long parseLong(String value)
    {
        try { return value == null ? null : Long.valueOf(value); }
        catch (NumberFormatException e) { return null; }
    }
}
