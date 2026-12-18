package com.ruoyi.system.domain;

import java.util.Date;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/** 悬赏申诉与仲裁。 */
public class CraftBountyAppeal extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long appealId;
    private Long bountyId;
    private String bountyNo;
    private String bountyTitle;
    private Integer reward;
    private Long publisherId;
    private String publisherNo;
    private String publisherNickname;
    private Long takerId;
    private String takerNo;
    private String takerNickname;
    private Long initiatorId;
    private String initiatorRole;
    private String appealType;
    private String fromStatus;
    private String status;
    private String result;
    private String faultParty;
    private Integer takerPoints;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date newDeadline;
    private String rulingReason;
    private String rulingBy;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date rulingTime;
    private List<CraftBountyEvidence> evidences;

    public Long getAppealId() { return appealId; }
    public void setAppealId(Long appealId) { this.appealId = appealId; }
    public Long getBountyId() { return bountyId; }
    public void setBountyId(Long bountyId) { this.bountyId = bountyId; }
    public String getBountyNo() { return bountyNo; }
    public void setBountyNo(String bountyNo) { this.bountyNo = bountyNo; }
    public String getBountyTitle() { return bountyTitle; }
    public void setBountyTitle(String bountyTitle) { this.bountyTitle = bountyTitle; }
    public Integer getReward() { return reward; }
    public void setReward(Integer reward) { this.reward = reward; }
    public Long getPublisherId() { return publisherId; }
    public void setPublisherId(Long publisherId) { this.publisherId = publisherId; }
    public String getPublisherNo() { return publisherNo; }
    public void setPublisherNo(String publisherNo) { this.publisherNo = publisherNo; }
    public String getPublisherNickname() { return publisherNickname; }
    public void setPublisherNickname(String publisherNickname) { this.publisherNickname = publisherNickname; }
    public Long getTakerId() { return takerId; }
    public void setTakerId(Long takerId) { this.takerId = takerId; }
    public String getTakerNo() { return takerNo; }
    public void setTakerNo(String takerNo) { this.takerNo = takerNo; }
    public String getTakerNickname() { return takerNickname; }
    public void setTakerNickname(String takerNickname) { this.takerNickname = takerNickname; }
    public Long getInitiatorId() { return initiatorId; }
    public void setInitiatorId(Long initiatorId) { this.initiatorId = initiatorId; }
    public String getInitiatorRole() { return initiatorRole; }
    public void setInitiatorRole(String initiatorRole) { this.initiatorRole = initiatorRole; }
    public String getAppealType() { return appealType; }
    public void setAppealType(String appealType) { this.appealType = appealType; }
    public String getFromStatus() { return fromStatus; }
    public void setFromStatus(String fromStatus) { this.fromStatus = fromStatus; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }
    public String getFaultParty() { return faultParty; }
    public void setFaultParty(String faultParty) { this.faultParty = faultParty; }
    public Integer getTakerPoints() { return takerPoints; }
    public void setTakerPoints(Integer takerPoints) { this.takerPoints = takerPoints; }
    public Date getNewDeadline() { return newDeadline; }
    public void setNewDeadline(Date newDeadline) { this.newDeadline = newDeadline; }
    public String getRulingReason() { return rulingReason; }
    public void setRulingReason(String rulingReason) { this.rulingReason = rulingReason; }
    public String getRulingBy() { return rulingBy; }
    public void setRulingBy(String rulingBy) { this.rulingBy = rulingBy; }
    public Date getRulingTime() { return rulingTime; }
    public void setRulingTime(Date rulingTime) { this.rulingTime = rulingTime; }
    public List<CraftBountyEvidence> getEvidences() { return evidences; }
    public void setEvidences(List<CraftBountyEvidence> evidences) { this.evidences = evidences; }
}
