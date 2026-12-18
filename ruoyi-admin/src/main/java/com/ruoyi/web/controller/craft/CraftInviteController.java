package com.ruoyi.web.controller.craft;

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
import com.ruoyi.system.domain.CraftInvite;
import com.ruoyi.system.domain.CraftRebate;
import com.ruoyi.system.service.ICraftInviteService;

/** 邀请关系、返利记录、疑似刷单审核 */
@RestController
@RequestMapping("/craft/invite")
public class CraftInviteController extends BaseController
{
    @Autowired
    private ICraftInviteService inviteService;

    @PreAuthorize("@ss.hasPermi('craft:invite:list')")
    @GetMapping("/list")
    public TableDataInfo list(CraftInvite invite) { startPage(); return getDataTable(inviteService.selectInviteList(invite)); }

    /** 按邀请人汇总：邀请人数、到店人数、累计返利（PRD 8.5） */
    @PreAuthorize("@ss.hasPermi('craft:invite:list')")
    @GetMapping("/summary")
    public TableDataInfo summary(CraftInvite invite) { startPage(); return getDataTable(inviteService.selectInviterSummary(invite)); }

    @PreAuthorize("@ss.hasPermi('craft:invite:list')")
    @GetMapping("/rebate/list")
    public TableDataInfo rebateList(CraftRebate rebate) { startPage(); return getDataTable(inviteService.selectRebateList(rebate)); }

    /** 疑似刷单审核：pass=true 补发待审核返利，false 作废（必须填写原因） */
    @PreAuthorize("@ss.hasPermi('craft:invite:review')")
    @Log(title = "疑似刷单审核", businessType = BusinessType.UPDATE)
    @PostMapping("/{inviteeId}/review")
    public AjaxResult review(@PathVariable Long inviteeId, @RequestBody Map<String, Object> body)
    {
        inviteService.review(inviteeId, Boolean.TRUE.equals(body.get("pass")), (String) body.get("remark"), getUsername());
        return success();
    }
}
