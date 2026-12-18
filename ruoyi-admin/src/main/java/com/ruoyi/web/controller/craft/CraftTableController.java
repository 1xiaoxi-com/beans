package com.ruoyi.web.controller.craft;

import java.util.Date;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.CraftTableBooking;
import com.ruoyi.system.domain.CraftTableLayoutRequest;
import com.ruoyi.system.domain.CraftTableOpenRequest;
import com.ruoyi.system.domain.CraftTableSeat;
import com.ruoyi.system.domain.CraftTableSession;
import com.ruoyi.system.service.ICraftBookingService;
import com.ruoyi.system.service.ICraftTableService;

@RestController
@RequestMapping("/craft/table")
public class CraftTableController extends BaseController
{
    @Autowired
    private ICraftTableService tableService;

    @Autowired
    private ICraftBookingService bookingService;

    @PreAuthorize("@ss.hasPermi('craft:table:list')")
    @GetMapping("/list")
    public AjaxResult list(CraftTableSeat seat) { return success(tableService.selectSeatList(seat)); }

    @PreAuthorize("@ss.hasPermi('craft:table:layout')")
    @GetMapping("/layout")
    public AjaxResult layout() { return success(tableService.selectLayout()); }

    @PreAuthorize("@ss.hasPermi('craft:table:edit')")
    @Log(title = "台位布局", businessType = BusinessType.UPDATE)
    @PutMapping("/layout")
    public AjaxResult saveLayout(@RequestBody CraftTableLayoutRequest request) { tableService.saveLayout(request, getUsername()); return success(); }

    @PreAuthorize("@ss.hasPermi('craft:table:list')")
    @GetMapping("/availability")
    public AjaxResult availability(@RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date startTime,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date endTime, Integer capacity)
    {
        return success(tableService.selectAvailability(startTime, endTime, capacity));
    }

    @PreAuthorize("@ss.hasPermi('craft:table:edit')")
    @Log(title = "台位预约", businessType = BusinessType.INSERT)
    @PostMapping("/booking")
    public AjaxResult booking(@RequestBody CraftTableBooking booking) { return success(tableService.createBooking(booking, getUsername())); }

    @PreAuthorize("@ss.hasPermi('craft:table:list')")
    @GetMapping("/booking/list")
    public TableDataInfo bookingList(CraftTableBooking booking) { startPage(); return getDataTable(tableService.selectBookingList(booking)); }

    @PreAuthorize("@ss.hasPermi('craft:table:edit')")
    @Log(title = "预约改期", businessType = BusinessType.UPDATE)
    @PutMapping("/booking/{bookingId}")
    public AjaxResult reschedule(@PathVariable Long bookingId,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date startTime,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date endTime)
    {
        tableService.rescheduleBooking(bookingId, startTime, endTime, getUsername());
        return success();
    }

    @PreAuthorize("@ss.hasPermi('craft:table:edit')")
    @Log(title = "预约取消", businessType = BusinessType.UPDATE)
    @PostMapping("/booking/{bookingId}/cancel")
    public AjaxResult cancel(@PathVariable Long bookingId) { tableService.cancelBooking(bookingId, getUsername()); return success(); }

    /** 美甲意向预约：电话确认后标记已确认，可同时指定/改派美甲师（PRD 7.10） */
    @PreAuthorize("@ss.hasPermi('craft:table:edit')")
    @Log(title = "美甲预约确认", businessType = BusinessType.UPDATE)
    @PostMapping("/booking/{bookingId}/confirm")
    public AjaxResult confirmIntent(@PathVariable Long bookingId, @RequestBody(required = false) Map<String, Long> body)
    {
        bookingService.confirmIntent(bookingId, body == null ? null : body.get("technicianId"), getUsername());
        return success();
    }

    @PreAuthorize("@ss.hasPermi('craft:table:edit')")
    @Log(title = "美甲预约取消", businessType = BusinessType.UPDATE)
    @PostMapping("/booking/{bookingId}/cancel-intent")
    public AjaxResult cancelIntent(@PathVariable Long bookingId) { bookingService.cancelIntent(bookingId, getUsername()); return success(); }

    @PreAuthorize("@ss.hasPermi('craft:table:open')")
    @Log(title = "开台", businessType = BusinessType.UPDATE)
    @PostMapping("/open")
    public AjaxResult open(@RequestBody CraftTableOpenRequest request) { return success(tableService.openTable(request, getUsername())); }

    @PreAuthorize("@ss.hasPermi('craft:table:open')")
    @Log(title = "台位换台", businessType = BusinessType.UPDATE)
    @PostMapping("/transfer")
    public AjaxResult transfer(@RequestBody Map<String, Long> body)
    {
        tableService.transferSeat(body.get("fromSeatId"), body.get("toSeatId"), getUsername());
        return success();
    }

    @PreAuthorize("@ss.hasPermi('craft:table:open')")
    @Log(title = "修改计时", businessType = BusinessType.UPDATE)
    @PutMapping("/timer")
    public AjaxResult updateTimer(@RequestBody Map<String, Object> body)
    {
        Long seatId = body.get("seatId") == null ? null : Long.valueOf(String.valueOf(body.get("seatId")));
        Object dur = body.get("durationMinutes");
        Integer durationMinutes = dur == null || String.valueOf(dur).isBlank() ? null : Integer.valueOf(String.valueOf(dur));
        tableService.updateTimer(seatId, durationMinutes, getUsername());
        return success();
    }

    @PreAuthorize("@ss.hasPermi('craft:table:open')")
    @Log(title = "作废开台", businessType = BusinessType.UPDATE)
    @PostMapping("/void")
    public AjaxResult voidSession(@RequestBody Map<String, Object> body)
    {
        Long seatId = body.get("seatId") == null ? null : Long.valueOf(String.valueOf(body.get("seatId")));
        String reason = body.get("reason") == null ? null : String.valueOf(body.get("reason"));
        tableService.voidSession(seatId, reason, getUsername());
        return success();
    }

    @PreAuthorize("@ss.hasPermi('craft:table:list')")
    @GetMapping("/session/list")
    public TableDataInfo sessionList(CraftTableSession session) { startPage(); return getDataTable(tableService.selectSessionList(session)); }
}
