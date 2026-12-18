package com.ruoyi.system.service;

import java.util.Date;
import java.util.List;
import com.ruoyi.system.domain.CraftTableBooking;
import com.ruoyi.system.domain.CraftTableFloor;
import com.ruoyi.system.domain.CraftTableLayoutRequest;
import com.ruoyi.system.domain.CraftTableOpenRequest;
import com.ruoyi.system.domain.CraftTableSeat;
import com.ruoyi.system.domain.CraftTableSession;

public interface ICraftTableService
{
    List<CraftTableSeat> selectSeatList(CraftTableSeat seat);
    List<CraftTableFloor> selectLayout();
    void saveLayout(CraftTableLayoutRequest request, String username);
    List<CraftTableSeat> selectAvailability(Date startTime, Date endTime, Integer capacity);
    CraftTableBooking createBooking(CraftTableBooking booking, String username);
    List<CraftTableBooking> selectBookingList(CraftTableBooking booking);
    void rescheduleBooking(Long bookingId, Date startTime, Date endTime, String username);
    void cancelBooking(Long bookingId, String username);
    CraftTableSession openTable(CraftTableOpenRequest request, String username);
    void closeTable(Long seatId, String username);
    void transferSeat(Long fromSeatId, Long toSeatId, String username);
    void updateTimer(Long seatId, Integer durationMinutes, String username);
    void voidSession(Long seatId, String reason, String username);
    List<CraftTableSession> selectSessionList(CraftTableSession session);
}
