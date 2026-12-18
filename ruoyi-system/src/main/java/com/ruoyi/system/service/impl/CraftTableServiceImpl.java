package com.ruoyi.system.service.impl;

import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.CraftMember;
import com.ruoyi.system.domain.CraftTableArea;
import com.ruoyi.system.domain.CraftTableBooking;
import com.ruoyi.system.domain.CraftTableFloor;
import com.ruoyi.system.domain.CraftTableLayoutRequest;
import com.ruoyi.system.domain.CraftTableOpenRequest;
import com.ruoyi.system.domain.CraftTableSeat;
import com.ruoyi.system.domain.CraftTableSession;
import com.ruoyi.system.mapper.CraftMemberMapper;
import com.ruoyi.system.mapper.CraftTableMapper;
import com.ruoyi.system.service.ICraftTableService;

@Service
public class CraftTableServiceImpl implements ICraftTableService
{
    private static final Set<String> SOURCES = Set.of("MINI_PROGRAM", "ADMIN");

    /** 从未启用过的台位状态，与「已停用」区分。 */
    private static final String STATUS_UNUSED = "UNUSED";
    private static final String STATUS_OCCUPIED = "OCCUPIED";
    private static final String STATUS_FREE = "FREE";
    private static final String STATUS_RESERVED = "RESERVED";

    @Autowired
    private CraftTableMapper tableMapper;

    @Autowired
    private CraftMemberMapper memberMapper;

    @Override public List<CraftTableSeat> selectSeatList(CraftTableSeat seat) { return tableMapper.selectSeatList(seat); }
    @Override public List<CraftTableFloor> selectLayout() { return tableMapper.selectLayout(); }
    @Override public List<CraftTableBooking> selectBookingList(CraftTableBooking booking) { return tableMapper.selectBookingList(booking); }
    @Override public List<CraftTableSession> selectSessionList(CraftTableSession session) { return tableMapper.selectSessionList(session); }

    @Override
    @Transactional
    public void saveLayout(CraftTableLayoutRequest request, String username)
    {
        if (request == null) throw new ServiceException("布局数据不能为空");
        List<CraftTableFloor> floors = request.getFloors();
        if (floors == null || floors.size() != 2 || floors.stream().anyMatch(f -> f.getFloorId() == null)
                || floors.stream().map(CraftTableFloor::getFloorId).distinct().count() != 2
                || floors.stream().anyMatch(f -> f.getFloorId() != 1L && f.getFloorId() != 2L))
        {
            throw new ServiceException("布局必须包含固定的一层和二层");
        }
        List<Long> deletedSeatIds = request.getDeletedSeatIds() == null ? List.of() : request.getDeletedSeatIds();
        List<Long> deletedAreaIds = request.getDeletedAreaIds() == null ? List.of() : request.getDeletedAreaIds();

        // 先校验整棵树，避免写到一半才失败。
        Set<String> seatNames = new LinkedHashSet<>();
        Set<Long> payloadSeatIds = new LinkedHashSet<>();
        for (CraftTableFloor floor : floors)
        {
            if (floor.getAreas() == null) continue;
            for (CraftTableArea area : floor.getAreas())
            {
                trimArea(area);
                validateArea(area);
                if (area.getSeats() == null) continue;
                for (CraftTableSeat seat : area.getSeats())
                {
                    trimSeat(seat);
                    validateSeat(seat);
                    if (seat.getSeatId() != null && !payloadSeatIds.add(seat.getSeatId())) throw new ServiceException("同一个台位在布局中出现了多次");
                    if (!seatNames.add(seat.getSeatName())) throw new ServiceException("台位名称重复：" + seat.getSeatName());
                }
            }
        }
        for (Long seatId : deletedSeatIds)
        {
            if (payloadSeatIds.contains(seatId)) throw new ServiceException("台位不能同时提交保存和删除");
        }

        // upsert 区域与台位；先写后删，否则「删除区域但保留下属台位（已移到别处）」会被误判为区域仍占用。
        for (CraftTableFloor floor : floors)
        {
            if (floor.getAreas() == null) continue;
            for (CraftTableArea area : floor.getAreas())
            {
                area.setFloorId(floor.getFloorId());
                if (area.getAreaId() == null) tableMapper.insertArea(area);
                else if (tableMapper.updateArea(area) != 1) throw new ServiceException("区域不存在或属于其他楼层");
                if (area.getSeats() == null) continue;
                for (CraftTableSeat seat : area.getSeats())
                {
                    seat.setFloorId(floor.getFloorId());
                    seat.setAreaId(area.getAreaId());
                    if (seat.getSeatId() == null)
                    {
                        seat.setCreateBy(username);
                        tableMapper.insertSeat(seat);
                    }
                    else
                    {
                        CraftTableSeat current = tableMapper.selectSeatForUpdate(seat.getSeatId());
                        if (current == null) throw new ServiceException("台位不存在");
                        if (Boolean.FALSE.equals(seat.getEnabled()) && Boolean.TRUE.equals(current.getEnabled())) assertSeatStoppable(current);
                        seat.setUpdateBy(username);
                        if (tableMapper.updateSeat(seat) != 1) throw new ServiceException("台位布局保存失败");
                    }
                }
            }
        }

        for (Long seatId : deletedSeatIds)
        {
            CraftTableSeat current = tableMapper.selectSeatForUpdate(seatId);
            if (current == null) continue;
            assertSeatRemovable(current);
            tableMapper.softDeleteSeat(seatId, username);
        }

        for (Long areaId : deletedAreaIds)
        {
            if (tableMapper.countLiveSeatsByArea(areaId) > 0) throw new ServiceException("该区域下仍有台位，请先移除或转移台位");
            tableMapper.softDeleteArea(areaId);
        }

        // 唯一索引已移除，改名/新建造成的重名在这里兜底（含跨楼层）。
        String duplicated = tableMapper.selectDuplicateSeatName();
        if (duplicated != null) throw new ServiceException("台位名称已存在：" + duplicated);
    }

    @Override
    public List<CraftTableSeat> selectAvailability(Date startTime, Date endTime, Integer capacity)
    {
        validateTime(startTime, endTime);
        if (capacity != null && capacity <= 0) throw new ServiceException("人数必须大于零");
        return tableMapper.selectAvailability(startTime, endTime, capacity);
    }

    @Override
    @Transactional
    public CraftTableBooking createBooking(CraftTableBooking booking, String username)
    {
        if (booking == null || booking.getSeatId() == null) throw new ServiceException("请选择台位");
        validateTime(booking.getStartTime(), booking.getEndTime());
        if (booking.getStartTime().before(new Date())) throw new ServiceException("预约开始时间不能早于当前时间");
        if (booking.getSource() == null || !SOURCES.contains(booking.getSource())) throw new ServiceException("预约来源无效");
        if (blank(booking.getCustomerName()) || blank(booking.getPhone())) throw new ServiceException("客户姓名和手机号不能为空");
        CraftTableSeat seat = tableMapper.selectSeatForUpdate(booking.getSeatId());
        if (seat == null) throw new ServiceException("台位不存在");
        if (!Boolean.TRUE.equals(seat.getEnabled())) throw new ServiceException(unusableSeatMessage(seat, "预约"));
        if (tableMapper.countBookingConflict(booking.getSeatId(), booking.getStartTime(), booking.getEndTime(), null) > 0) throw new ServiceException("该时段台位已被预约");
        // 项目按台位所在区域定，不采用前端传值
        booking.setBizType("NAIL".equals(seat.getBizType()) ? "NAIL" : "BEAD");
        booking.setStatus(STATUS_RESERVED);
        booking.setCreateBy(username);
        tableMapper.insertBooking(booking);
        tableMapper.updateSeatReservationStatus(booking.getSeatId());
        return booking;
    }

    @Override
    @Transactional
    public void rescheduleBooking(Long bookingId, Date startTime, Date endTime, String username)
    {
        if (bookingId == null) throw new ServiceException("请选择预约");
        validateTime(startTime, endTime);
        if (startTime.before(new Date())) throw new ServiceException("预约开始时间不能早于当前时间");
        CraftTableBooking booking = tableMapper.selectBookingById(bookingId);
        if (booking == null) throw new ServiceException("预约不存在");
        tableMapper.selectSeatForUpdate(booking.getSeatId());
        booking = tableMapper.selectBookingForUpdate(bookingId);
        if (!STATUS_RESERVED.equals(booking.getStatus())) throw new ServiceException("仅待核销预约可改期");
        if (tableMapper.countBookingConflict(booking.getSeatId(), startTime, endTime, bookingId) > 0) throw new ServiceException("该时段台位已被预约");
        if (tableMapper.updateBookingTime(bookingId, startTime, endTime, username) != 1) throw new ServiceException("预约状态已变化");
        tableMapper.updateSeatReservationStatus(booking.getSeatId());
    }

    @Override
    @Transactional
    public void cancelBooking(Long bookingId, String username)
    {
        CraftTableBooking booking = tableMapper.selectBookingById(bookingId);
        if (booking == null) throw new ServiceException("预约不存在");
        tableMapper.selectSeatForUpdate(booking.getSeatId());
        booking = tableMapper.selectBookingForUpdate(bookingId);
        if (tableMapper.updateBookingStatus(bookingId, STATUS_RESERVED, "CANCELLED", username) != 1) throw new ServiceException("仅待核销预约可取消");
        tableMapper.updateSeatReservationStatus(booking.getSeatId());
    }

    @Override
    @Transactional
    public CraftTableSession openTable(CraftTableOpenRequest request, String username)
    {
        if (request == null || request.getSeatId() == null) throw new ServiceException("请选择台位");
        Integer durationMinutes = request.getDurationMinutes();
        if (durationMinutes != null && (durationMinutes < 1 || durationMinutes > 1440)) throw new ServiceException("计时时长必须在1到1440分钟之间");
        // 加锁顺序和小程序下预约一致：先会员、后台位。要关联的会员（店员识别的，或预约带来的）先锁住：
        // 同一会员的并发开台排队判断「一台一人」，也避免和会员自己正在提交的预约互相等锁
        Long memberToLock = request.getMemberId();
        if (memberToLock == null && request.getBookingId() != null && !Boolean.TRUE.equals(request.getSkipBookingMember()))
        {
            CraftTableBooking peek = tableMapper.selectBookingById(request.getBookingId());
            if (peek != null) memberToLock = peek.getMemberId();
        }
        if (memberToLock != null) tableMapper.lockMember(memberToLock);
        CraftTableSeat seat = tableMapper.selectSeatForUpdate(request.getSeatId());
        if (seat == null) throw new ServiceException("台位不存在");
        if (!Boolean.TRUE.equals(seat.getEnabled())) throw new ServiceException(unusableSeatMessage(seat, "开台"));
        CraftTableBooking booking = null;
        if (request.getBookingId() != null)
        {
            booking = tableMapper.selectBookingForUpdate(request.getBookingId());
            Date now = new Date();
            if (booking == null || !request.getSeatId().equals(booking.getSeatId()) || !STATUS_RESERVED.equals(booking.getStatus())
                    || booking.getStartTime().after(now) || !booking.getEndTime().after(now)) throw new ServiceException("预约无效、未到时间或已过期");
        }
        else if (!STATUS_FREE.equals(seat.getStatus()))
        {
            throw new ServiceException("该台位已有预约或正在使用中");
        }
        Long memberId = request.getMemberId();
        if (request.getMemberId() != null)
        {
            CraftMember member = memberMapper.selectMemberById(request.getMemberId());
            if (member == null) throw new ServiceException("会员不存在");
            if (CraftMember.STATUS_DISABLED.equals(member.getStatus())) throw new ServiceException("该会员已停用");
            // 一个台位只供一位顾客，同一会员不能同时占用两个台位，否则积分会重复发放
            if (tableMapper.countOpenSessionByMember(request.getMemberId()) > 0) throw new ServiceException("该会员已在其他台位开台");
        }
        else if (booking != null && booking.getMemberId() != null && !Boolean.TRUE.equals(request.getSkipBookingMember()))
        {
            // 核销开台默认带上预约的会员；同一会员一次约多台时只有一台带会员，其余按散客开台。先锁会员行，让同一会员的并发核销排队判断
            tableMapper.lockMember(booking.getMemberId());
            CraftMember member = memberMapper.selectMemberById(booking.getMemberId());
            if (member != null && !CraftMember.STATUS_DISABLED.equals(member.getStatus())
                    && tableMapper.countOpenSessionByMember(booking.getMemberId()) == 0) memberId = booking.getMemberId();
        }
        if (tableMapper.occupySeat(request.getSeatId()) != 1) throw new ServiceException("该台位已被占用或未启用");
        CraftTableSession session = new CraftTableSession();
        session.setSeatId(request.getSeatId());
        session.setBookingId(request.getBookingId());
        session.setMemberId(memberId);
        session.setCustomerName(booking == null ? request.getCustomerName() : booking.getCustomerName());
        session.setPhone(booking == null ? request.getPhone() : booking.getPhone());
        session.setOpenTime(new Date());
        session.setDurationMinutes(durationMinutes);
        if (durationMinutes != null) session.setPlannedEndTime(new Date(session.getOpenTime().getTime() + durationMinutes * 60_000L));
        session.setStatus("OPEN");
        session.setCreateBy(username);
        tableMapper.insertSession(session);
        if (booking != null && tableMapper.updateBookingStatus(booking.getBookingId(), STATUS_RESERVED, "CHECKED_IN", username) != 1) throw new ServiceException("预约状态已变化");
        return session;
    }

    @Override
    @Transactional
    public void closeTable(Long seatId, String username)
    {
        CraftTableSeat seat = tableMapper.selectSeatForUpdate(seatId);
        if (seat == null) throw new ServiceException("台位不存在");
        CraftTableSession session = tableMapper.selectActiveSessionForUpdate(seatId);
        if (session == null || tableMapper.closeSession(session.getSessionId(), username) != 1) throw new ServiceException("该台位未开台或状态已变化");
        if (session.getBookingId() != null && tableMapper.updateBookingStatus(session.getBookingId(), "CHECKED_IN", "COMPLETED", username) != 1) throw new ServiceException("预约状态已变化");
        if (tableMapper.releaseSeat(seatId) != 1) throw new ServiceException("台位释放失败");
    }

    /** 未启用台位不可开台/预约，区分「从未使用」与「已停用」。 */
    private String unusableSeatMessage(CraftTableSeat seat, String action)
    {
        return STATUS_UNUSED.equals(seat.getStatus())
                ? "该台位尚未使用，请先在台位布局中启用后再" + action
                : "该台位已停用，无法" + action;
    }

    /** 使用中或存在未核销预约的台位不允许停用：停用后推导状态恒为已停用，客人到点将无法开台。 */
    private void assertSeatStoppable(CraftTableSeat current)
    {
        if (STATUS_OCCUPIED.equals(current.getStatus())) throw new ServiceException("台位「" + current.getSeatName() + "」正在使用中，不能停用");
        if (tableMapper.countReservedBookings(current.getSeatId()) > 0) throw new ServiceException("台位「" + current.getSeatName() + "」存在未核销预约，请先取消预约再停用");
    }

    /** 删除同样是软删除，但使用中或留有预约的台位必须挡下来，否则流水与预约会对不上。 */
    private void assertSeatRemovable(CraftTableSeat current)
    {
        if (STATUS_OCCUPIED.equals(current.getStatus())) throw new ServiceException("台位「" + current.getSeatName() + "」正在使用中，不能删除");
        if (tableMapper.countReservedBookings(current.getSeatId()) > 0) throw new ServiceException("台位「" + current.getSeatName() + "」存在未核销预约，请先取消预约再删除");
    }

    private void validateArea(CraftTableArea area)
    {
        if (area == null || blank(area.getAreaName())) throw new ServiceException("区域名称不能为空");
        if (area.getBizType() != null && !"BEAD".equals(area.getBizType()) && !"NAIL".equals(area.getBizType())) throw new ServiceException("区域业务类型无效");
    }

    private void validateSeat(CraftTableSeat seat)
    {
        if (seat == null || blank(seat.getSeatName()) || seat.getX() == null || seat.getY() == null
                || seat.getRotation() == null || seat.getWidth() == null || seat.getWidth() <= 0
                || seat.getHeight() == null || seat.getHeight() <= 0 || seat.getCapacity() == null
                || seat.getCapacity() <= 0 || seat.getEnabled() == null) throw new ServiceException("台位名称、坐标、旋转、宽高、容量和启停状态必须有效");
    }

    private void trimArea(CraftTableArea area)
    {
        if (area != null && area.getAreaName() != null) area.setAreaName(area.getAreaName().trim());
    }

    private void trimSeat(CraftTableSeat seat)
    {
        if (seat != null && seat.getSeatName() != null) seat.setSeatName(seat.getSeatName().trim());
    }

    private void validateTime(Date startTime, Date endTime)
    {
        if (startTime == null || endTime == null || !endTime.after(startTime)) throw new ServiceException("预约起止时间无效");
    }

    private boolean blank(String value) { return value == null || value.isBlank(); }
}
