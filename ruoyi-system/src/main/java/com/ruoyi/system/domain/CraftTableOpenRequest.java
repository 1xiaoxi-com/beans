package com.ruoyi.system.domain;

public class CraftTableOpenRequest
{
    private Long seatId;
    private Long bookingId;
    private Long memberId;
    /** 服务美甲师 ID（美甲工位开台选填） */
    private Long technicianId;
    private String customerName;
    private String phone;
    private Integer durationMinutes;
    /** 核销预约开台时不继承预约上的会员，按散客开台 */
    private Boolean skipBookingMember;

    public Long getSeatId() { return seatId; }
    public void setSeatId(Long seatId) { this.seatId = seatId; }
    public Long getBookingId() { return bookingId; }
    public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }
    public Long getTechnicianId() { return technicianId; }
    public void setTechnicianId(Long technicianId) { this.technicianId = technicianId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
    public Boolean getSkipBookingMember() { return skipBookingMember; }
    public void setSkipBookingMember(Boolean skipBookingMember) { this.skipBookingMember = skipBookingMember; }
}
