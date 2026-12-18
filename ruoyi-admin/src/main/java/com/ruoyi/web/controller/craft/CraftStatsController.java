package com.ruoyi.web.controller.craft;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.system.service.ICraftStatsService;

/** 经营数据与工作台（PRD 8.7）。日期为 yyyy-MM-dd，为空时默认最近 30 天。 */
@RestController
@RequestMapping("/craft/stats")
public class CraftStatsController extends BaseController
{
    @Autowired
    private ICraftStatsService statsService;

    /** 工作台：今日开台数、今日储值扣款、今日发放积分、待处理事项 */
    @GetMapping("/workbench")
    public AjaxResult workbench() { return success(statsService.workbench()); }

    @PreAuthorize("@ss.hasPermi('craft:stats:view')")
    @GetMapping("/channel")
    public AjaxResult channel(String start, String end) { return success(statsService.channel(start, end)); }

    @PreAuthorize("@ss.hasPermi('craft:stats:view')")
    @GetMapping("/package")
    public AjaxResult packageMatch(String start, String end) { return success(statsService.packageMatch(start, end)); }

    @PreAuthorize("@ss.hasPermi('craft:stats:view')")
    @GetMapping("/member")
    public AjaxResult member(String start, String end) { return success(statsService.member(start, end)); }

    @PreAuthorize("@ss.hasPermi('craft:stats:view')")
    @GetMapping("/points")
    public AjaxResult points(String start, String end) { return success(statsService.points(start, end)); }
}
