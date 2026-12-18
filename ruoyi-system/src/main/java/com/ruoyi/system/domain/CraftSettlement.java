package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Sensitive;
import com.ruoyi.common.core.domain.BaseEntity;
import com.ruoyi.common.enums.DesensitizedType;

/** 消费单：一次开台结算一张。 */
public class CraftSettlement extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    public static final String STATUS_DONE = "DONE";
    public static final String STATUS_REVOKED = "REVOKED";

    private Long settleId;
    private String settleNo;
    private Long sessionId;
    private Long seatId;
    private String seatName;
    private Long memberId;
    private String memberNo;
    private String memberNickname;
    @Sensitive(desensitizedType = DesensitizedType.PHONE)
    private String memberPhone;
    private String bizType;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date openTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date closeTime;
    private Integer actualMinutes;
    private Long matchedPackageId;
    private String matchedPackageName;
    private Boolean changed;
    private String changeReason;
    private String payChannel;
    private BigDecimal storedAmount;
    private BigDecimal deductAmount;
    private BigDecimal cashAmount;
    private BigDecimal deductGift;
    private BigDecimal deductRebate;
    private BigDecimal deductPrincipal;
    private Integer points;
    private String noScoreReason;
    private String status;
    private String revokeBy;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date revokeTime;
    private String revokeReason;
    private List<CraftSettlementItem> items;

    public Long getSettleId() { return settleId; }
    public void setSettleId(Long settleId) { this.settleId = settleId; }
    public String getSettleNo() { return settleNo; }
    public void setSettleNo(String settleNo) { this.settleNo = settleNo; }
    public Long getSessionId() { return sessionId; }
    public void setSessionId(Long sessionId) { this.sessionId = sessionId; }
    public Long getSeatId() { return seatId; }
    public void setSeatId(Long seatId) { this.seatId = seatId; }
    public String getSeatName() { return seatName; }
    public void setSeatName(String seatName) { this.seatName = seatName; }
    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }
    public String getMemberNo() { return memberNo; }
    public void setMemberNo(String memberNo) { this.memberNo = memberNo; }
    public String getMemberNickname() { return memberNickname; }
    public void setMemberNickname(String memberNickname) { this.memberNickname = memberNickname; }
    public String getMemberPhone() { return memberPhone; }
    public void setMemberPhone(String memberPhone) { this.memberPhone = memberPhone; }
    public String getBizType() { return bizType; }
    public void setBizType(String bizType) { this.bizType = bizType; }
    public Date getOpenTime() { return openTime; }
    public void setOpenTime(Date openTime) { this.openTime = openTime; }
    public Date getCloseTime() { return closeTime; }
    public void setCloseTime(Date closeTime) { this.closeTime = closeTime; }
    public Integer getActualMinutes() { return actualMinutes; }
    public void setActualMinutes(Integer actualMinutes) { this.actualMinutes = actualMinutes; }
    public Long getMatchedPackageId() { return matchedPackageId; }
    public void setMatchedPackageId(Long matchedPackageId) { this.matchedPackageId = matchedPackageId; }
    public String getMatchedPackageName() { return matchedPackageName; }
    public void setMatchedPackageName(String matchedPackageName) { this.matchedPackageName = matchedPackageName; }
    public Boolean getChanged() { return changed; }
    public void setChanged(Boolean changed) { this.changed = changed; }
    public String getChangeReason() { return changeReason; }
    public void setChangeReason(String changeReason) { this.changeReason = changeReason; }
    public String getPayChannel() { return payChannel; }
    public void setPayChannel(String payChannel) { this.payChannel = payChannel; }
    public BigDecimal getStoredAmount() { return storedAmount; }
    public void setStoredAmount(BigDecimal storedAmount) { this.storedAmount = storedAmount; }
    public BigDecimal getDeductAmount() { return deductAmount; }
    public void setDeductAmount(BigDecimal deductAmount) { this.deductAmount = deductAmount; }
    public BigDecimal getCashAmount() { return cashAmount; }
    public void setCashAmount(BigDecimal cashAmount) { this.cashAmount = cashAmount; }
    public BigDecimal getDeductGift() { return deductGift; }
    public void setDeductGift(BigDecimal deductGift) { this.deductGift = deductGift; }
    public BigDecimal getDeductRebate() { return deductRebate; }
    public void setDeductRebate(BigDecimal deductRebate) { this.deductRebate = deductRebate; }
    public BigDecimal getDeductPrincipal() { return deductPrincipal; }
    public void setDeductPrincipal(BigDecimal deductPrincipal) { this.deductPrincipal = deductPrincipal; }
    public Integer getPoints() { return points; }
    public void setPoints(Integer points) { this.points = points; }
    public String getNoScoreReason() { return noScoreReason; }
    public void setNoScoreReason(String noScoreReason) { this.noScoreReason = noScoreReason; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getRevokeBy() { return revokeBy; }
    public void setRevokeBy(String revokeBy) { this.revokeBy = revokeBy; }
    public Date getRevokeTime() { return revokeTime; }
    public void setRevokeTime(Date revokeTime) { this.revokeTime = revokeTime; }
    public String getRevokeReason() { return revokeReason; }
    public void setRevokeReason(String revokeReason) { this.revokeReason = revokeReason; }
    public List<CraftSettlementItem> getItems() { return items; }
    public void setItems(List<CraftSettlementItem> items) { this.items = items; }
}
