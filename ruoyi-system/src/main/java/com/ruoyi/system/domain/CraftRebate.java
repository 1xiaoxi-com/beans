package com.ruoyi.system.domain;

import java.math.BigDecimal;
import com.ruoyi.common.core.domain.BaseEntity;

/** 返利记录：每张消费单最多一条。 */
public class CraftRebate extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    public static final String TYPE_FIRST = "FIRST";
    public static final String TYPE_CONTINUE = "CONTINUE";
    public static final String STATUS_GRANTED = "GRANTED";
    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_REVOKED = "REVOKED";
    public static final String STATUS_VOIDED = "VOIDED";

    private Long rebateId;
    private Long inviteeId;
    private String inviteeNo;
    private String inviteeNickname;
    private Long inviterId;
    private String inviterNo;
    private String inviterNickname;
    private Long settleId;
    private String settleNo;
    private String rebateType;
    private String payChannel;
    private BigDecimal baseAmount;
    private BigDecimal rate;
    private BigDecimal amount;
    private Integer newcomerPoints;
    private String ruleSnapshot;
    private String status;

    public Long getRebateId() { return rebateId; }
    public void setRebateId(Long rebateId) { this.rebateId = rebateId; }
    public Long getInviteeId() { return inviteeId; }
    public void setInviteeId(Long inviteeId) { this.inviteeId = inviteeId; }
    public String getInviteeNo() { return inviteeNo; }
    public void setInviteeNo(String inviteeNo) { this.inviteeNo = inviteeNo; }
    public String getInviteeNickname() { return inviteeNickname; }
    public void setInviteeNickname(String inviteeNickname) { this.inviteeNickname = inviteeNickname; }
    public Long getInviterId() { return inviterId; }
    public void setInviterId(Long inviterId) { this.inviterId = inviterId; }
    public String getInviterNo() { return inviterNo; }
    public void setInviterNo(String inviterNo) { this.inviterNo = inviterNo; }
    public String getInviterNickname() { return inviterNickname; }
    public void setInviterNickname(String inviterNickname) { this.inviterNickname = inviterNickname; }
    public Long getSettleId() { return settleId; }
    public void setSettleId(Long settleId) { this.settleId = settleId; }
    public String getSettleNo() { return settleNo; }
    public void setSettleNo(String settleNo) { this.settleNo = settleNo; }
    public String getRebateType() { return rebateType; }
    public void setRebateType(String rebateType) { this.rebateType = rebateType; }
    public String getPayChannel() { return payChannel; }
    public void setPayChannel(String payChannel) { this.payChannel = payChannel; }
    public BigDecimal getBaseAmount() { return baseAmount; }
    public void setBaseAmount(BigDecimal baseAmount) { this.baseAmount = baseAmount; }
    public BigDecimal getRate() { return rate; }
    public void setRate(BigDecimal rate) { this.rate = rate; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public Integer getNewcomerPoints() { return newcomerPoints; }
    public void setNewcomerPoints(Integer newcomerPoints) { this.newcomerPoints = newcomerPoints; }
    public String getRuleSnapshot() { return ruleSnapshot; }
    public void setRuleSnapshot(String ruleSnapshot) { this.ruleSnapshot = ruleSnapshot; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
