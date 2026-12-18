package com.ruoyi.web.controller.craft;

import java.util.Date;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.CraftTitle;
import com.ruoyi.system.service.ICraftHonorService;

/** 排行榜与称号（PRD 7.8、8.6） */
@RestController
@RequestMapping("/craft/honor")
public class CraftHonorController extends BaseController
{
    @Autowired
    private ICraftHonorService honorService;

    /** 实时榜单：periodType = MONTH / QUARTER / ALL */
    @PreAuthorize("@ss.hasPermi('craft:bounty:list')")
    @GetMapping("/rank/live")
    public AjaxResult live(@RequestParam String board, @RequestParam String periodType) { return success(honorService.liveRank(board, periodType, 50)); }

    @PreAuthorize("@ss.hasPermi('craft:bounty:list')")
    @GetMapping("/rank/periods")
    public AjaxResult periods() { return success(honorService.archivePeriods()); }

    @PreAuthorize("@ss.hasPermi('craft:bounty:list')")
    @GetMapping("/rank/archive")
    public AjaxResult archive(@RequestParam String periodKey) { return success(honorService.archive(periodKey, null)); }

    /** 手动结算上一周期（定时任务漏跑时补跑）；已结算的周期跳过 */
    @PreAuthorize("@ss.hasPermi('craft:rank:reward')")
    @Log(title = "榜单结算", businessType = BusinessType.OTHER)
    @PostMapping("/rank/settle")
    public AjaxResult settle() { return success(honorService.settlePreviousPeriods(new Date(), getUsername())); }

    @PreAuthorize("@ss.hasPermi('craft:rank:reward')")
    @Log(title = "榜单奖励发放", businessType = BusinessType.UPDATE)
    @PostMapping("/rank/{archiveId}/grant")
    public AjaxResult grant(@PathVariable Long archiveId) { honorService.grantReward(archiveId, getUsername()); return success(); }

    @PreAuthorize("@ss.hasPermi('craft:rank:reward')")
    @Log(title = "榜单奖励撤回", businessType = BusinessType.UPDATE)
    @PostMapping("/rank/{archiveId}/revoke")
    public AjaxResult revoke(@PathVariable Long archiveId) { honorService.revokeReward(archiveId, getUsername()); return success(); }

    @PreAuthorize("@ss.hasPermi('craft:title:list')")
    @GetMapping("/title/list")
    public AjaxResult titles(CraftTitle query) { return success(honorService.selectTitleList(query)); }

    @PreAuthorize("@ss.hasPermi('craft:title:edit')")
    @Log(title = "称号", businessType = BusinessType.UPDATE)
    @PostMapping("/title")
    public AjaxResult saveTitle(@RequestBody CraftTitle title) { honorService.saveTitle(title); return success(); }

    @PreAuthorize("@ss.hasPermi('craft:title:edit')")
    @Log(title = "称号", businessType = BusinessType.DELETE)
    @DeleteMapping("/title/{titleId}")
    public AjaxResult deleteTitle(@PathVariable Long titleId) { honorService.deleteTitle(titleId); return success(); }

    /** 称号持有人，或某会员的称号 */
    @PreAuthorize("@ss.hasPermi('craft:title:list')")
    @GetMapping("/member-title/list")
    public AjaxResult memberTitles(Long memberId, Long titleId) { return success(honorService.selectMemberTitles(memberId, titleId, true)); }

    @PreAuthorize("@ss.hasPermi('craft:title:grant')")
    @Log(title = "授予称号", businessType = BusinessType.GRANT)
    @PostMapping("/member-title/grant")
    public AjaxResult grantTitle(@RequestBody Map<String, Long> body) { honorService.grantAssigned(body.get("memberId"), body.get("titleId"), getUsername()); return success(); }

    @PreAuthorize("@ss.hasPermi('craft:title:grant')")
    @Log(title = "收回称号", businessType = BusinessType.UPDATE)
    @PostMapping("/member-title/{id}/revoke")
    public AjaxResult revokeTitle(@PathVariable Long id) { honorService.revokeMemberTitle(id, getUsername()); return success(); }
}
