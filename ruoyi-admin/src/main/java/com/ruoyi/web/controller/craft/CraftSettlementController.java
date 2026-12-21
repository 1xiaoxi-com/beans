package com.ruoyi.web.controller.craft;

import java.util.List;
import java.util.Map;
import jakarta.servlet.http.HttpServletResponse;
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
import com.ruoyi.system.domain.CraftSettleRequest;
import com.ruoyi.system.domain.CraftSettlement;
import com.ruoyi.system.service.ICraftSettlementService;

/** 开台结算与消费单 */
@RestController
@RequestMapping("/craft/settle")
public class CraftSettlementController extends BaseController
{
    @Autowired
    private ICraftSettlementService settlementService;

    /** 结算窗口：实际时长、系统匹配套餐、可选套餐 */
    @PreAuthorize("@ss.hasPermi('craft:table:close')")
    @GetMapping("/preview/{seatId}")
    public AjaxResult preview(@PathVariable Long seatId) { return success(settlementService.preview(seatId)); }

    /** 结束台位并结算 */
    @PreAuthorize("@ss.hasPermi('craft:table:close')")
    @Log(title = "开台结算", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult settle(@RequestBody CraftSettleRequest request) { return success(settlementService.settle(request, getUsername())); }

    @PreAuthorize("@ss.hasPermi('craft:settle:list')")
    @GetMapping("/list")
    public TableDataInfo list(CraftSettlement settlement) { startPage(); List<CraftSettlement> list = settlementService.selectSettlementList(settlement); return getDataTable(list); }

    @PreAuthorize("@ss.hasPermi('craft:settle:list')")
    @Log(title = "消费单导出", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, CraftSettlement settlement)
    {
        List<CraftSettlement> list = settlementService.selectSettlementList(settlement);
        new ExcelUtil<>(CraftSettlement.class).exportExcel(response, list, "消费单");
    }

    @PreAuthorize("@ss.hasPermi('craft:settle:list')")
    @GetMapping("/{settleId}")
    public AjaxResult getInfo(@PathVariable Long settleId) { return success(settlementService.selectSettlementById(settleId)); }

    @PreAuthorize("@ss.hasPermi('craft:settle:revoke')")
    @Log(title = "撤销结算", businessType = BusinessType.UPDATE)
    @PostMapping("/{settleId}/revoke")
    public AjaxResult revoke(@PathVariable Long settleId, @RequestBody Map<String, String> body)
    {
        settlementService.revoke(settleId, body == null ? null : body.get("reason"), getUsername());
        return success();
    }
}
