package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Sensitive;
import com.ruoyi.common.core.domain.BaseEntity;
import com.ruoyi.common.enums.DesensitizedType;

/** 本金提现申请。 */
public class CraftWithdraw extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_REJECTED = "REJECTED";
    public static final String STATUS_CANCELLED = "CANCELLED";
    public static final String STATUS_PAYING = "PAYING";
    public static final String STATUS_COMPLETED = "COMPLETED";

    private Long withdrawId;
    private String withdrawNo;
    private Long memberId;
    private String memberNo;
    private String memberNickname;
    @Sensitive(desensitizedType = DesensitizedType.PHONE)
    private String memberPhone;
    private BigDecimal principal;
    private BigDecimal giftUsed;
    private BigDecimal rebateDebt;
    private BigDecimal giftForfeit;
    private BigDecimal amount;
    private Integer clawedPoints;
    private String status;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date applyTime;
    private String reviewBy;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date reviewTime;
    private String rejectReason;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date completeTime;
    private List<CraftWithdrawItem> items;

    public Long getWithdrawId() { return withdrawId; }
    public void setWithdrawId(Long withdrawId) { this.withdrawId = withdrawId; }
    public String getWithdrawNo() { return withdrawNo; }
    public void setWithdrawNo(String withdrawNo) { this.withdrawNo = withdrawNo; }
    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }
    public String getMemberNo() { return memberNo; }
    public void setMemberNo(String memberNo) { this.memberNo = memberNo; }
    public String getMemberNickname() { return memberNickname; }
    public void setMemberNickname(String memberNickname) { this.memberNickname = memberNickname; }
    public String getMemberPhone() { return memberPhone; }
    public void setMemberPhone(String memberPhone) { this.memberPhone = memberPhone; }
    public BigDecimal getPrincipal() { return principal; }
    public void setPrincipal(BigDecimal principal) { this.principal = principal; }
    public BigDecimal getGiftUsed() { return giftUsed; }
    public void setGiftUsed(BigDecimal giftUsed) { this.giftUsed = giftUsed; }
    public BigDecimal getRebateDebt() { return rebateDebt; }
    public void setRebateDebt(BigDecimal rebateDebt) { this.rebateDebt = rebateDebt; }
    public BigDecimal getGiftForfeit() { return giftForfeit; }
    public void setGiftForfeit(BigDecimal giftForfeit) { this.giftForfeit = giftForfeit; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public Integer getClawedPoints() { return clawedPoints; }
    public void setClawedPoints(Integer clawedPoints) { this.clawedPoints = clawedPoints; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Date getApplyTime() { return applyTime; }
    public void setApplyTime(Date applyTime) { this.applyTime = applyTime; }
    public String getReviewBy() { return reviewBy; }
    public void setReviewBy(String reviewBy) { this.reviewBy = reviewBy; }
    public Date getReviewTime() { return reviewTime; }
    public void setReviewTime(Date reviewTime) { this.reviewTime = reviewTime; }
    public String getRejectReason() { return rejectReason; }
    public void setRejectReason(String rejectReason) { this.rejectReason = rejectReason; }
    public Date getCompleteTime() { return completeTime; }
    public void setCompleteTime(Date completeTime) { this.completeTime = completeTime; }
    public List<CraftWithdrawItem> getItems() { return items; }
    public void setItems(List<CraftWithdrawItem> items) { this.items = items; }
}
