package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.CraftTableArea;
import com.ruoyi.system.domain.CraftTableBooking;
import com.ruoyi.system.domain.CraftTableFloor;
import com.ruoyi.system.domain.CraftTableSeat;
import com.ruoyi.system.domain.CraftTableSession;

public interface CraftTableMapper
{
    List<CraftTableFloor> selectLayout();
    List<CraftTableArea> selectAreasByFloorId(Long floorId);
    List<CraftTableSeat> selectSeatsByAreaId(Long areaId);
    List<CraftTableSeat> selectSeatList(CraftTableSeat seat);
    List<CraftTableSeat> selectAvailability(@Param("startTime") Date startTime, @Param("endTime") Date endTime, @Param("capacity") Integer capacity);
    CraftTableSeat selectSeatForUpdate(Long seatId);
    CraftTableSeat selectSeatById(Long seatId);
    String selectDuplicateSeatName();
    int countReservedBookings(Long seatId);
    int countLiveSeatsByArea(Long areaId);
    int insertArea(CraftTableArea area);
    int updateArea(CraftTableArea area);
    int softDeleteArea(Long areaId);
    int insertSeat(CraftTableSeat seat);
    int updateSeat(CraftTableSeat seat);
    int softDeleteSeat(@Param("seatId") Long seatId, @Param("updateBy") String updateBy);
    int countBookingConflict(@Param("seatId") Long seatId, @Param("startTime") Date startTime, @Param("endTime") Date endTime, @Param("excludeBookingId") Long excludeBookingId);
    int insertBooking(CraftTableBooking booking);
    CraftTableBooking selectBookingById(Long bookingId);
    CraftTableBooking selectBookingForUpdate(Long bookingId);
    List<CraftTableBooking> selectBookingList(CraftTableBooking booking);
    int updateBookingStatus(@Param("bookingId") Long bookingId, @Param("fromStatus") String fromStatus, @Param("status") String status, @Param("updateBy") String updateBy);
    int confirmIntentBooking(@Param("bookingId") Long bookingId, @Param("technicianId") Long technicianId, @Param("updateBy") String updateBy);
    int checkInNailBooking(@Param("bookingId") Long bookingId, @Param("seatId") Long seatId, @Param("technicianId") Long technicianId, @Param("fromStatus") String fromStatus, @Param("updateBy") String updateBy);
    int countNailSlotBookings(@Param("startTime") Date startTime, @Param("endTime") Date endTime);
    int countTechnicianBookingConflict(@Param("technicianId") Long technicianId, @Param("startTime") Date startTime, @Param("endTime") Date endTime, @Param("excludeBookingId") Long excludeBookingId);
    List<Long> selectBookedTechnicianIds(@Param("startTime") Date startTime, @Param("endTime") Date endTime);
    int countEnabledNailSeats();
    int updateBookingTime(@Param("bookingId") Long bookingId, @Param("startTime") Date startTime, @Param("endTime") Date endTime, @Param("updateBy") String updateBy);
    int occupySeat(Long seatId);
    int updateSeatReservationStatus(Long seatId);
    /** 锁会员行，保证同一会员并发预约时上限校验有效 */
    Long lockMember(Long memberId);
    int countMemberActiveBookings(@Param("memberId") Long memberId, @Param("now") Date now);
    List<CraftTableBooking> selectBookingsByGroupForUpdate(String groupNo);
    List<Long> selectExpiredBookingIds(@Param("now") Date now);
    int releaseSeat(Long seatId);
    int insertSession(CraftTableSession session);
    List<CraftTableSession> selectSessionList(CraftTableSession session);
    CraftTableSession selectActiveSessionForUpdate(Long seatId);
    CraftTableSession selectActiveSession(Long seatId);
    int updateSessionMember(@Param("sessionId") Long sessionId, @Param("memberId") Long memberId);
    int updateSessionSettle(@Param("sessionId") Long sessionId, @Param("settleId") Long settleId);
    int updateSessionSeat(@Param("sessionId") Long sessionId, @Param("seatId") Long seatId, @Param("updateBy") String updateBy);
    int updateSessionTimer(@Param("sessionId") Long sessionId, @Param("durationMinutes") Integer durationMinutes, @Param("plannedEndTime") Date plannedEndTime, @Param("updateBy") String updateBy);
    int voidSession(@Param("sessionId") Long sessionId, @Param("updateBy") String updateBy);
    int countOpenSessionByMember(Long memberId);
    int closeSession(@Param("sessionId") Long sessionId, @Param("updateBy") String updateBy);
}
