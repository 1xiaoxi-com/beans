package com.ruoyi.web.controller.app;

import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.LimitType;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.framework.security.context.AppMemberContextHolder;
import com.ruoyi.system.service.ICraftBookingService;

/**
 * 小程序到店预约（PRD 7.10）。不返回台位以外的门店内部信息；本期不收定金。
 */
@RestController
@RequestMapping("/app/booking")
public class AppBookingController extends BaseController
{
    @Autowired
    private ICraftBookingService bookingService;

    /** 可预约日期、时段与剩余拼豆台位 */
    @GetMapping("/options")
    public AjaxResult options(String date) { return success(bookingService.options(date)); }

    /** 预约：JSON 请求体，bizType = BEAD / NAIL，date = yyyy-MM-dd，slot = HH:mm-HH:mm，people 拼豆人数，packageId/technicianId/remark 美甲可选 */
    @RateLimiter(key = "app_booking:", time = 60, count = 10, limitType = LimitType.IP)
    @PostMapping
    public AjaxResult book(@RequestBody Map<String, String> body)
    {
        return success(bookingService.book(AppMemberContextHolder.getMemberId(), body.get("bizType"), body.get("date"), body.get("slot"),
                parsePeople(body.get("people")), parseLong(body.get("packageId")), parseLong(body.get("technicianId")), body.get("remark")));
    }

    @GetMapping("/mine")
    public AjaxResult mine() { return success(bookingService.mine(AppMemberContextHolder.getMemberId())); }

    @PostMapping("/{groupNo}/cancel")
    public AjaxResult cancel(@PathVariable String groupNo)
    {
        bookingService.cancel(AppMemberContextHolder.getMemberId(), groupNo);
        return success();
    }

    private static Integer parsePeople(String value)
    {
        try { return value == null || value.isBlank() ? null : Integer.valueOf(value.trim()); }
        catch (NumberFormatException e) { throw new ServiceException("到店人数不正确"); }
    }

    private static Long parseLong(String value)
    {
        try { return value == null || value.isBlank() ? null : Long.valueOf(value.trim()); }
        catch (NumberFormatException e) { throw new ServiceException("参数格式不正确"); }
    }
}
