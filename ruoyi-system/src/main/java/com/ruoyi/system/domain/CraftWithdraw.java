package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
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
    @Excel(name = "提现单号")
    private String withdrawNo;
    private Long memberId;
    @Excel(name = "会员号")
    private String memberNo;
    @Excel(name = "会员昵称")
    private String memberNickname;
    @Sensitive(desensitizedType = DesensitizedType.PHONE)
    private String memberPhone;
    @Excel(name = "本金余额")
    private BigDecimal principal;
    @Excel(name = "扣回已用赠金")
    private BigDecimal giftUsed;
    @Excel(name = "返利欠额")
    private BigDecimal rebateDebt;
    @Excel(name = "清零赠金")
    private BigDecimal giftForfeit;
    @Excel(name = "提现金额")
    private BigDecimal amount;
    @Excel(name = "扣回积分")
    private Integer clawedPoints;
    @Excel(name = "状态", readConverterExp = "PENDING=待审核,PAYING=打款中,COMPLETED=已完成,REJECTED=已驳回,CANCELLED=已撤回")
    private String status;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "申请时间", dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date applyTime;
    @Excel(name = "审核人")
    private String reviewBy;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "审核时间", dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date reviewTime;
    @Excel(name = "驳回原因")
    private String rejectReason;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "完成时间", dateFormat = "yyyy-MM-dd HH:mm:ss")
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
