package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/** 邀请关系：被邀请人首次注册时绑定，不可更改。 */
public class CraftInvite extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    public static final String RISK_NORMAL = "NORMAL";
    public static final String RISK_SUSPECT = "SUSPECT";
    public static final String RISK_PASSED = "PASSED";
    public static final String RISK_REJECTED = "REJECTED";

    private Long inviteeId;
    private String inviteeNo;
    private String inviteeNickname;
    private String inviteeAvatar;
    private Long inviterId;
    private String inviterNo;
    private String inviterNickname;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date bindTime;
    private Long firstSettleId;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date firstSettleTime;
    private String riskStatus;
    private String riskReason;
    private String reviewBy;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date reviewTime;
    private String reviewRemark;
    private Integer rebateTimes;
    private BigDecimal rebateTotal;

    public Long getInviteeId() { return inviteeId; }
    public void setInviteeId(Long inviteeId) { this.inviteeId = inviteeId; }
    public String getInviteeNo() { return inviteeNo; }
    public void setInviteeNo(String inviteeNo) { this.inviteeNo = inviteeNo; }
    public String getInviteeNickname() { return inviteeNickname; }
    public void setInviteeNickname(String inviteeNickname) { this.inviteeNickname = inviteeNickname; }
    public String getInviteeAvatar() { return inviteeAvatar; }
    public void setInviteeAvatar(String inviteeAvatar) { this.inviteeAvatar = inviteeAvatar; }
    public Long getInviterId() { return inviterId; }
    public void setInviterId(Long inviterId) { this.inviterId = inviterId; }
    public String getInviterNo() { return inviterNo; }
    public void setInviterNo(String inviterNo) { this.inviterNo = inviterNo; }
    public String getInviterNickname() { return inviterNickname; }
    public void setInviterNickname(String inviterNickname) { this.inviterNickname = inviterNickname; }
    public Date getBindTime() { return bindTime; }
    public void setBindTime(Date bindTime) { this.bindTime = bindTime; }
    public Long getFirstSettleId() { return firstSettleId; }
    public void setFirstSettleId(Long firstSettleId) { this.firstSettleId = firstSettleId; }
    public Date getFirstSettleTime() { return firstSettleTime; }
    public void setFirstSettleTime(Date firstSettleTime) { this.firstSettleTime = firstSettleTime; }
    public String getRiskStatus() { return riskStatus; }
    public void setRiskStatus(String riskStatus) { this.riskStatus = riskStatus; }
    public String getRiskReason() { return riskReason; }
    public void setRiskReason(String riskReason) { this.riskReason = riskReason; }
    public String getReviewBy() { return reviewBy; }
    public void setReviewBy(String reviewBy) { this.reviewBy = reviewBy; }
    public Date getReviewTime() { return reviewTime; }
    public void setReviewTime(Date reviewTime) { this.reviewTime = reviewTime; }
    public String getReviewRemark() { return reviewRemark; }
    public void setReviewRemark(String reviewRemark) { this.reviewRemark = reviewRemark; }
    public Integer getRebateTimes() { return rebateTimes; }
    public void setRebateTimes(Integer rebateTimes) { this.rebateTimes = rebateTimes; }
    public BigDecimal getRebateTotal() { return rebateTotal; }
    public void setRebateTotal(BigDecimal rebateTotal) { this.rebateTotal = rebateTotal; }
}
