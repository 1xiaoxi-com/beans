package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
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
    @Excel(name = "消费单号")
    private String settleNo;
    private Long sessionId;
    private Long seatId;
    @Excel(name = "台位")
    private String seatName;
    private Long memberId;
    @Excel(name = "会员号")
    private String memberNo;
    @Excel(name = "会员昵称")
    private String memberNickname;
    @Sensitive(desensitizedType = DesensitizedType.PHONE)
    private String memberPhone;
    @Excel(name = "业务类型", readConverterExp = "BEAD=拼豆,NAIL=美甲")
    private String bizType;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "开台时间", dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date openTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "结算时间", dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date closeTime;
    @Excel(name = "实际时长(分)")
    private Integer actualMinutes;
    private Long matchedPackageId;
    @Excel(name = "系统匹配套餐")
    private String matchedPackageName;
    @Excel(name = "是否改选", readConverterExp = "true=是,false=否")
    private Boolean changed;
    @Excel(name = "改选原因")
    private String changeReason;
    @Excel(name = "支付渠道", readConverterExp = "STORED=储值,MEITUAN=美团,DOUYIN=抖音,ONSITE=现场支付")
    private String payChannel;
    @Excel(name = "储值价合计")
    private BigDecimal storedAmount;
    private Long memberCouponId;
    @Excel(name = "优惠券")
    private String couponName;
    @Excel(name = "券抵扣")
    private BigDecimal couponDiscount;
    @Excel(name = "余额扣款")
    private BigDecimal deductAmount;
    @Excel(name = "现场补差")
    private BigDecimal cashAmount;
    @Excel(name = "扣赠送金")
    private BigDecimal deductGift;
    @Excel(name = "扣返利金")
    private BigDecimal deductRebate;
    @Excel(name = "扣本金")
    private BigDecimal deductPrincipal;
    @Excel(name = "发放积分")
    private Integer points;
    @Excel(name = "不计分原因")
    private String noScoreReason;
    @Excel(name = "状态", readConverterExp = "DONE=已完成,REVOKED=已撤销")
    private String status;
    @Excel(name = "撤销人")
    private String revokeBy;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "撤销时间", dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date revokeTime;
    @Excel(name = "撤销原因")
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
    public Long getMemberCouponId() { return memberCouponId; }
    public void setMemberCouponId(Long memberCouponId) { this.memberCouponId = memberCouponId; }
    public String getCouponName() { return couponName; }
    public void setCouponName(String couponName) { this.couponName = couponName; }
    public BigDecimal getCouponDiscount() { return couponDiscount; }
    public void setCouponDiscount(BigDecimal couponDiscount) { this.couponDiscount = couponDiscount; }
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
