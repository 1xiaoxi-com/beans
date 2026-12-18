package com.ruoyi.web.controller.craft;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.system.domain.CraftInbound;
import com.ruoyi.system.service.ICraftInboundService;

@RestController
@RequestMapping("/craft/product/inbound")
public class CraftInboundController extends BaseController
{
    @Autowired private ICraftInboundService inboundService;
    @PreAuthorize("@ss.hasPermi('craft:product:inbound:list')")
    @GetMapping("/list") public TableDataInfo list(CraftInbound inbound) { startPage(); List<CraftInbound> list = inboundService.selectInboundList(inbound); return getDataTable(list); }
    @PreAuthorize("@ss.hasPermi('craft:product:inbound:list')")
    @GetMapping("/summary") public AjaxResult summary() { return success(inboundService.selectSummary()); }
    @Log(title="购买记录", businessType=BusinessType.EXPORT)
    @PreAuthorize("@ss.hasPermi('craft:product:inbound:export')")
    @PostMapping("/export") public void export(HttpServletResponse response, CraftInbound inbound) { ExcelUtil<CraftInbound> util = new ExcelUtil<CraftInbound>(CraftInbound.class); util.exportExcel(response, inboundService.selectInboundList(inbound), "购买记录"); }
    @PreAuthorize("@ss.hasPermi('craft:product:inbound:query')")
    @GetMapping("/{id}") public AjaxResult getInfo(@PathVariable Long id) { return success(inboundService.selectInboundById(id)); }
    @PreAuthorize("@ss.hasPermi('craft:product:inbound:add')") @Log(title="购买记录", businessType=BusinessType.INSERT)
    @PostMapping public AjaxResult add(@RequestBody CraftInbound inbound) { inbound.setCreateBy(getUsername()); return toAjax(inboundService.saveInbound(inbound)); }
    @PreAuthorize("@ss.hasPermi('craft:product:inbound:edit')") @Log(title="购买记录", businessType=BusinessType.UPDATE)
    @PutMapping public AjaxResult edit(@RequestBody CraftInbound inbound) { inbound.setUpdateBy(getUsername()); return toAjax(inboundService.updateInbound(inbound)); }
    @PreAuthorize("@ss.hasPermi('craft:product:inbound:remove')") @DeleteMapping("/{id}") public AjaxResult remove(@PathVariable Long id) { return toAjax(inboundService.deleteInbound(id)); }
}
