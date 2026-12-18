package com.ruoyi.system.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.system.domain.CraftMember;
import com.ruoyi.system.domain.CraftNailTechnician;
import com.ruoyi.system.domain.CraftPackage;
import com.ruoyi.system.domain.CraftTableBooking;
import com.ruoyi.system.domain.CraftTableSeat;
import com.ruoyi.system.mapper.CraftMemberMapper;
import com.ruoyi.system.mapper.CraftNailTechnicianMapper;
import com.ruoyi.system.mapper.CraftPackageMapper;
import com.ruoyi.system.mapper.CraftTableMapper;
import com.ruoyi.system.service.ICraftBookingService;
import com.ruoyi.system.service.ICraftRuleService;

@Service
public class CraftBookingServiceImpl implements ICraftBookingService
{
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final String RESERVED = "RESERVED";
    private static final String CANCELLED = "CANCELLED";
    private static final String SOURCE = "MINI_PROGRAM";
    private static final String[] WEEK = { "周一", "周二", "周三", "周四", "周五", "周六", "周日" };

    @Autowired
    private CraftTableMapper tableMapper;

    @Autowired
    private CraftMemberMapper memberMapper;

    @Autowired
    private ICraftRuleService ruleService;

    @Autowired
    private CraftPackageMapper packageMapper;

    @Autowired
    private CraftNailTechnicianMapper technicianMapper;

    @Override
    public Map<String, Object> options(String date)
    {
        List<LocalDate> days = days();
        LocalDate day = date == null || date.isBlank() ? days.get(0) : parseDay(date, days);
        List<Map<String, Object>> dayList = new ArrayList<>();
        LocalDate today = LocalDate.now(ZONE);
        for (LocalDate d : days)
        {
            Map<String, Object> item = new HashMap<>();
            item.put("date", d.toString());
            item.put("label", d.equals(today) ? "今天" : d.equals(today.plusDays(1)) ? "明天" : WEEK[d.getDayOfWeek().getValue() - 1]);
            item.put("short", d.getMonthValue() + "/" + d.getDayOfMonth());
            dayList.add(item);
        }
        List<Map<String, Object>> slotList = new ArrayList<>();
        Date now = new Date();
        int nailMaxPerSlot = nailMaxPerSlot();
        for (String slot : slots())
        {
            Date[] range = range(day, slot);
            Map<String, Object> item = new HashMap<>();
            item.put("slot", slot);
            boolean past = !range[0].after(now);
            item.put("past", past);
            item.put("beadLeft", past ? 0 : freeBeadSeats(range[0], range[1]).size());
            int nailUsed = past ? nailMaxPerSlot : tableMapper.countNailSlotBookings(range[0], range[1]);
            item.put("nailLeft", Math.max(0, nailMaxPerSlot - nailUsed));
            item.put("bookedTechnicianIds", past ? List.of() : tableMapper.selectBookedTechnicianIds(range[0], range[1]));
            slotList.add(item);
        }
        List<Map<String, Object>> nailPackages = new ArrayList<>();
        for (CraftPackage p : packageMapper.selectActivePackages())
        {
            if (!CraftPackage.BIZ_NAIL.equals(p.getBizType())) continue;
            Map<String, Object> pm = new HashMap<>();
            pm.put("id", p.getPackageId());
            pm.put("name", p.getPackageName());
            pm.put("storedPrice", p.getStoredPrice());
            pm.put("platformPrice", p.getPlatformPrice());
            nailPackages.add(pm);
        }
        List<Map<String, Object>> technicians = new ArrayList<>();
        for (CraftNailTechnician t : technicianMapper.selectEnabledTechnicians())
        {
            Map<String, Object> tm = new HashMap<>();
            tm.put("id", t.getTechnicianId());
            tm.put("name", t.getName());
            tm.put("title", t.getTitle());
            tm.put("specialty", t.getSpecialty());
            tm.put("avatar", t.getAvatar());
            technicians.add(tm);
        }
        Map<String, Object> result = new HashMap<>();
        result.put("days", dayList);
        result.put("date", day.toString());
        result.put("slots", slotList);
        result.put("maxPeople", ruleService.getInt("craft.booking.maxPeople"));
        result.put("nailMaxPerSlot", nailMaxPerSlot);
        result.put("nailSeatsCount", tableMapper.countEnabledNailSeats());
        result.put("nailPackages", nailPackages);
        result.put("technicians", technicians);
        return result;
    }

    @Override
    @Transactional
    public Map<String, Object> book(Long memberId, String bizType, String date, String slot, Integer people, Long packageId, Long technicianId, String remark)
    {
        CraftMember member = memberMapper.selectMemberById(memberId);
        if (member == null || CraftMember.STATUS_DISABLED.equals(member.getStatus())) throw new ServiceException("会员不存在或已停用");
        // 小程序预约需要绑定手机号（PRD 7.10）
        if (member.getPhone() == null || member.getPhone().isEmpty()) throw new ServiceException("预约前请先绑定手机号");
        boolean nail = CraftPackage.BIZ_NAIL.equals(bizType);
        if (!nail && !CraftPackage.BIZ_BEAD.equals(bizType)) throw new ServiceException("请选择预约项目");
        if (slot == null || !slots().contains(slot)) throw new ServiceException("请选择预约时段");
        Date[] range = range(parseDay(date, days()), slot);
        if (!range[0].after(new Date())) throw new ServiceException("该时段已开始，请选择其他时段");
        int count = nail ? 1 : people == null ? 1 : people;
        int maxPeople = ruleService.getInt("craft.booking.maxPeople");
        if (count < 1 || count > maxPeople) throw new ServiceException("单次预约人数为 1 到 " + maxPeople + " 人");

        // 锁会员行，同一会员并发提交时上限校验有效
        tableMapper.lockMember(memberId);
        int maxActive = ruleService.getInt("craft.booking.maxActive");
        if (tableMapper.countMemberActiveBookings(memberId, new Date()) >= maxActive) throw new ServiceException("你已有 " + maxActive + " 个待到店的预约，请到店或取消后再预约");

        String groupNo = "R" + DateUtils.dateTimeNow(DateUtils.YYYYMMDDHHMMSS) + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
        String name = member.getNickname() == null || member.getNickname().isBlank() ? "微信用户" : member.getNickname();
        String note = remark == null ? null : remark.trim();
        if (note != null && note.length() > 200) note = note.substring(0, 200);
        if (note != null && note.isEmpty()) note = null;

        List<String> seatNames = new ArrayList<>();
        String serviceName = null;
        String technicianName = null;
        if (nail)
        {
            int nailMax = nailMaxPerSlot();
            if (tableMapper.countNailSlotBookings(range[0], range[1]) >= nailMax)
            {
                throw new ServiceException("该时段美甲名额已约满，请换个时段");
            }
            if (packageId != null)
            {
                CraftPackage pkg = packageMapper.selectPackageById(packageId);
                if (pkg == null || !"0".equals(pkg.getStatus()) || !CraftPackage.BIZ_NAIL.equals(pkg.getBizType()))
                {
                    throw new ServiceException("所选美甲项目不存在或已下架");
                }
                serviceName = pkg.getPackageName();
            }
            if (technicianId != null)
            {
                CraftNailTechnician tech = technicianMapper.selectTechnicianForUpdate(technicianId);
                if (tech == null || !Boolean.TRUE.equals(tech.getEnabled())) throw new ServiceException("所选美甲师当前不可预约");
                if (tableMapper.countTechnicianBookingConflict(technicianId, range[0], range[1], null) > 0)
                {
                    throw new ServiceException("美甲师「" + tech.getName() + "」在该时段已被预约，请更换美甲师或时段");
                }
                technicianName = tech.getName();
            }
            insert(null, memberId, CraftPackage.BIZ_NAIL, groupNo, name, member.getPhone(), range, INTENT, technicianId, packageId, serviceName, note);
        }
        else
        {
            // 一台一人：按台位顺序加锁并复查冲突，并发预约同一时段不会超订
            for (CraftTableSeat candidate : freeBeadSeats(range[0], range[1]))
            {
                if (seatNames.size() >= count) break;
                CraftTableSeat seat = tableMapper.selectSeatForUpdate(candidate.getSeatId());
                if (seat == null || !Boolean.TRUE.equals(seat.getEnabled())) continue;
                if (tableMapper.countBookingConflict(seat.getSeatId(), range[0], range[1], null) > 0) continue;
                insert(seat.getSeatId(), memberId, CraftPackage.BIZ_BEAD, groupNo, name, member.getPhone(), range, RESERVED, null, null, null, note);
                tableMapper.updateSeatReservationStatus(seat.getSeatId());
                seatNames.add(seat.getSeatName());
            }
            if (seatNames.size() < count) throw new ServiceException(seatNames.isEmpty() ? "该时段拼豆台位已约满" : "该时段只剩 " + seatNames.size() + " 个台位，请减少人数或换个时段");
        }
        Map<String, Object> result = new HashMap<>();
        result.put("groupNo", groupNo);
        result.put("bizType", bizType);
        result.put("startTime", range[0]);
        result.put("endTime", range[1]);
        result.put("seats", seatNames);
        result.put("serviceName", serviceName);
        result.put("technicianName", technicianName);
        result.put("remark", note);
        result.put("status", nail ? INTENT : RESERVED);
        return result;
    }

    @Override
    public List<Map<String, Object>> mine(Long memberId)
    {
        CraftTableBooking query = new CraftTableBooking();
        query.setMemberId(memberId);
        Map<String, Map<String, Object>> groups = new LinkedHashMap<>();
        Date now = new Date();
        for (CraftTableBooking b : tableMapper.selectBookingList(query))
        {
            String key = b.getGroupNo() == null ? "B" + b.getBookingId() : b.getGroupNo();
            Map<String, Object> g = groups.get(key);
            if (g == null)
            {
                if (groups.size() >= 50) break;
                g = new HashMap<>();
                g.put("groupNo", b.getGroupNo());
                g.put("bizType", b.getBizType());
                g.put("startTime", b.getStartTime());
                g.put("endTime", b.getEndTime());
                g.put("status", b.getStatus());
                g.put("serviceName", b.getServiceName());
                g.put("technicianName", b.getTechnicianName());
                g.put("remark", b.getRemark());
                g.put("seats", new ArrayList<String>());
                g.put("cancellable", false);
                groups.put(key, g);
            }
            if (b.getSeatName() != null) ((List<String>) g.get("seats")).add(b.getSeatName());
            // 同一组里只要还有未到店的预约，整组显示为该状态
            if (isOpen(b.getStatus()))
            {
                g.put("status", b.getStatus());
                if (b.getStartTime().after(now) && b.getGroupNo() != null) g.put("cancellable", true);
            }
        }
        return new ArrayList<>(groups.values());
    }

    @Override
    @Transactional
    public void cancel(Long memberId, String groupNo)
    {
        if (groupNo == null || groupNo.isBlank()) throw new ServiceException("预约不存在");
        List<CraftTableBooking> list = tableMapper.selectBookingsByGroupForUpdate(groupNo);
        if (list.isEmpty() || list.stream().anyMatch(b -> !memberId.equals(b.getMemberId()))) throw new ServiceException("预约不存在");
        Date now = new Date();
        int count = 0;
        for (CraftTableBooking b : list)
        {
            if (!isOpen(b.getStatus())) continue;
            if (!b.getStartTime().after(now)) throw new ServiceException("预约时间已开始，请联系门店");
            if (b.getSeatId() != null) tableMapper.selectSeatForUpdate(b.getSeatId());
            if (tableMapper.updateBookingStatus(b.getBookingId(), b.getStatus(), CANCELLED, "member") == 1)
            {
                count++;
                if (b.getSeatId() != null) tableMapper.updateSeatReservationStatus(b.getSeatId());
            }
        }
        if (count == 0) throw new ServiceException("该预约已到店或已取消");
    }

    @Override
    @Transactional
    public void confirmIntent(Long bookingId, Long technicianId, String operator)
    {
        CraftTableBooking booking = bookingId == null ? null : tableMapper.selectBookingForUpdate(bookingId);
        if (booking == null || !INTENT.equals(booking.getStatus())) throw new ServiceException("该预约不是待确认的美甲意向");
        Long assignedTech = technicianId != null ? technicianId : booking.getTechnicianId();
        if (assignedTech != null)
        {
            CraftNailTechnician tech = technicianMapper.selectTechnicianForUpdate(assignedTech);
            if (tech == null || !Boolean.TRUE.equals(tech.getEnabled())) throw new ServiceException("所选美甲师不存在或已停用");
            if (tableMapper.countTechnicianBookingConflict(assignedTech, booking.getStartTime(), booking.getEndTime(), bookingId) > 0)
            {
                throw new ServiceException("美甲师「" + tech.getName() + "」在该时段已有其他预约");
            }
        }
        if (tableMapper.confirmIntentBooking(bookingId, technicianId, operator) != 1) throw new ServiceException("该预约不是待确认的美甲意向");
    }

    @Override
    @Transactional
    public void cancelIntent(Long bookingId, String operator)
    {
        CraftTableBooking b = bookingId == null ? null : tableMapper.selectBookingForUpdate(bookingId);
        if (b == null || (!INTENT.equals(b.getStatus()) && !CONFIRMED.equals(b.getStatus()))) throw new ServiceException("该预约不是美甲意向或已处理");
        if (tableMapper.updateBookingStatus(bookingId, b.getStatus(), CANCELLED, operator) != 1) throw new ServiceException("预约状态已变化");
    }

    @Override
    @Transactional
    public int expire(Date now)
    {
        int count = 0;
        for (Long bookingId : tableMapper.selectExpiredBookingIds(now))
        {
            CraftTableBooking b = tableMapper.selectBookingById(bookingId);
            if (b == null || (!RESERVED.equals(b.getStatus()) && !INTENT.equals(b.getStatus())) || b.getEndTime().after(now)) continue;
            // 和后台取消预约一样先锁台位行，避免和核销开台交叉；状态用条件更新，被别的操作抢先改掉的跳过
            if (b.getSeatId() != null) tableMapper.selectSeatForUpdate(b.getSeatId());
            if (tableMapper.updateBookingStatus(bookingId, b.getStatus(), EXPIRED, "system") != 1) continue;
            count++;
            if (b.getSeatId() != null) tableMapper.updateSeatReservationStatus(b.getSeatId());
        }
        return count;
    }

    @Override
    public List<CraftTableBooking> selectBookingList(CraftTableBooking query) { return tableMapper.selectBookingList(query); }

    // ===== 内部 =====

    private static boolean isOpen(String status) { return RESERVED.equals(status) || INTENT.equals(status) || CONFIRMED.equals(status); }

    /** 时段内可预约的拼豆台位：已启用、拼豆区域、没有时间冲突的预约；正在使用的台位只挡住会撞上的时段（见 selectAvailability） */
    private List<CraftTableSeat> freeBeadSeats(Date start, Date end)
    {
        List<CraftTableSeat> list = new ArrayList<>();
        for (CraftTableSeat seat : tableMapper.selectAvailability(start, end, null))
        {
            if (CraftPackage.BIZ_BEAD.equals(seat.getBizType())) list.add(seat);
        }
        return list;
    }

    private void insert(Long seatId, Long memberId, String bizType, String groupNo, String name, String phone, Date[] range, String status,
            Long technicianId, Long packageId, String serviceName, String remark)
    {
        CraftTableBooking booking = new CraftTableBooking();
        booking.setSeatId(seatId);
        booking.setMemberId(memberId);
        booking.setTechnicianId(technicianId);
        booking.setPackageId(packageId);
        booking.setServiceName(serviceName);
        booking.setBizType(bizType);
        booking.setGroupNo(groupNo);
        booking.setSource(SOURCE);
        booking.setCustomerName(name.length() > 50 ? name.substring(0, 50) : name);
        booking.setPhone(phone);
        booking.setStartTime(range[0]);
        booking.setEndTime(range[1]);
        booking.setStatus(status);
        booking.setRemark(remark);
        booking.setCreateBy("member");
        tableMapper.insertBooking(booking);
    }

    private int nailMaxPerSlot()
    {
        String val = ruleService.getOptional("craft.booking.nailMaxPerSlot");
        try { return val.isEmpty() ? 2 : Math.max(1, Integer.parseInt(val)); }
        catch (NumberFormatException e) { return 2; }
    }

    private List<LocalDate> days()
    {
        int n = Math.max(1, Math.min(60, ruleService.getInt("craft.booking.days")));
        LocalDate today = LocalDate.now(ZONE);
        List<LocalDate> list = new ArrayList<>();
        for (int i = 0; i < n; i++) list.add(today.plusDays(i));
        return list;
    }

    private static LocalDate parseDay(String value, List<LocalDate> days)
    {
        LocalDate day;
        try { day = LocalDate.parse(value == null ? "" : value.trim()); }
        catch (DateTimeParseException e) { throw new ServiceException("请选择预约日期"); }
        if (!days.contains(day)) throw new ServiceException("只能预约 " + days.get(0) + " 至 " + days.get(days.size() - 1) + " 的时段");
        return day;
    }

    /** 时段配置：10:00-12:00,13:00-15:00 …，格式不对的段跳过 */
    private List<String> slots()
    {
        List<String> list = new ArrayList<>();
        for (String part : ruleService.getString("craft.booking.slots").split(","))
        {
            String slot = part.trim();
            if (slot.matches("\\d{2}:\\d{2}-\\d{2}:\\d{2}") && slot.substring(6).compareTo(slot.substring(0, 5)) > 0) list.add(slot);
        }
        if (list.isEmpty()) throw new ServiceException("预约时段配置有误，请联系门店");
        return list;
    }

    private static Date[] range(LocalDate day, String slot)
    {
        LocalTime start = LocalTime.parse(slot.substring(0, 5));
        LocalTime end = LocalTime.parse(slot.substring(6));
        return new Date[] { toDate(LocalDateTime.of(day, start)), toDate(LocalDateTime.of(day, end)) };
    }

    private static Date toDate(LocalDateTime time) { return Date.from(time.atZone(ZONE).toInstant()); }
}
