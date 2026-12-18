package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/** 拼豆悬赏（PRD 7.7）。 */
public class CraftBounty extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    public static final String REVIEWING = "REVIEWING";
    public static final String OPEN = "OPEN";
    public static final String MAKING = "MAKING";
    public static final String ACCEPTING = "ACCEPTING";
    public static final String APPEALING = "APPEALING";
    public static final String DONE = "DONE";
    public static final String REJECTED = "REJECTED";
    public static final String CANCELLED = "CANCELLED";
    public static final String EXPIRED = "EXPIRED";
    public static final String TAKE_SELECT = "SELECT";
    public static final String TAKE_FIRST = "FIRST";
    public static final String MATERIAL_SELF = "SELF";
    public static final String MATERIAL_PUBLISHER = "PUBLISHER";

    private Long bountyId;
    private String bountyNo;
    private Long publisherId;
    private String publisherNo;
    private String publisherNickname;
    private String publisherAvatar;
    private String publisherTitle;
    private String publisherTitleColor;
    private String title;
    private String requirement;
    private String images;
    private String difficulty;
    private String beadSize;
    private String finishedSize;
    private String productForm;
    private Integer reward;
    private BigDecimal serviceRate;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date deadline;
    private String materialMode;
    private String takeMode;
    private Long takerId;
    private String takerNo;
    private String takerNickname;
    private String takerAvatar;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date takenTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date startedTime;
    private String status;
    private String securityResult;
    private String reviewBy;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date reviewTime;
    private String rejectReason;
    private Boolean materialDeposited;
    private Boolean materialPicked;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date depositTime;
    private String cancelRequestBy;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date extendDeadline;
    private Integer takerPoints;
    private Integer feePoints;
    private Integer refundPoints;
    private String finishType;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date finishTime;
    private String closeReason;
    private Integer applyCount;

    public Long getBountyId() { return bountyId; }
    public void setBountyId(Long bountyId) { this.bountyId = bountyId; }
    public String getBountyNo() { return bountyNo; }
    public void setBountyNo(String bountyNo) { this.bountyNo = bountyNo; }
    public Long getPublisherId() { return publisherId; }
    public void setPublisherId(Long publisherId) { this.publisherId = publisherId; }
    public String getPublisherNo() { return publisherNo; }
    public void setPublisherNo(String publisherNo) { this.publisherNo = publisherNo; }
    public String getPublisherNickname() { return publisherNickname; }
    public void setPublisherNickname(String publisherNickname) { this.publisherNickname = publisherNickname; }
    public String getPublisherAvatar() { return publisherAvatar; }
    public void setPublisherAvatar(String publisherAvatar) { this.publisherAvatar = publisherAvatar; }
    public String getPublisherTitle() { return publisherTitle; }
    public void setPublisherTitle(String publisherTitle) { this.publisherTitle = publisherTitle; }
    public String getPublisherTitleColor() { return publisherTitleColor; }
    public void setPublisherTitleColor(String publisherTitleColor) { this.publisherTitleColor = publisherTitleColor; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getRequirement() { return requirement; }
    public void setRequirement(String requirement) { this.requirement = requirement; }
    public String getImages() { return images; }
    public void setImages(String images) { this.images = images; }
    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    public String getBeadSize() { return beadSize; }
    public void setBeadSize(String beadSize) { this.beadSize = beadSize; }
    public String getFinishedSize() { return finishedSize; }
    public void setFinishedSize(String finishedSize) { this.finishedSize = finishedSize; }
    public String getProductForm() { return productForm; }
    public void setProductForm(String productForm) { this.productForm = productForm; }
    public Integer getReward() { return reward; }
    public void setReward(Integer reward) { this.reward = reward; }
    public BigDecimal getServiceRate() { return serviceRate; }
    public void setServiceRate(BigDecimal serviceRate) { this.serviceRate = serviceRate; }
    public Date getDeadline() { return deadline; }
    public void setDeadline(Date deadline) { this.deadline = deadline; }
    public String getMaterialMode() { return materialMode; }
    public void setMaterialMode(String materialMode) { this.materialMode = materialMode; }
    public String getTakeMode() { return takeMode; }
    public void setTakeMode(String takeMode) { this.takeMode = takeMode; }
    public Long getTakerId() { return takerId; }
    public void setTakerId(Long takerId) { this.takerId = takerId; }
    public String getTakerNo() { return takerNo; }
    public void setTakerNo(String takerNo) { this.takerNo = takerNo; }
    public String getTakerNickname() { return takerNickname; }
    public void setTakerNickname(String takerNickname) { this.takerNickname = takerNickname; }
    public String getTakerAvatar() { return takerAvatar; }
    public void setTakerAvatar(String takerAvatar) { this.takerAvatar = takerAvatar; }
    public Date getTakenTime() { return takenTime; }
    public void setTakenTime(Date takenTime) { this.takenTime = takenTime; }
    public Date getStartedTime() { return startedTime; }
    public void setStartedTime(Date startedTime) { this.startedTime = startedTime; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getSecurityResult() { return securityResult; }
    public void setSecurityResult(String securityResult) { this.securityResult = securityResult; }
    public String getReviewBy() { return reviewBy; }
    public void setReviewBy(String reviewBy) { this.reviewBy = reviewBy; }
    public Date getReviewTime() { return reviewTime; }
    public void setReviewTime(Date reviewTime) { this.reviewTime = reviewTime; }
    public String getRejectReason() { return rejectReason; }
    public void setRejectReason(String rejectReason) { this.rejectReason = rejectReason; }
    public Boolean getMaterialDeposited() { return materialDeposited; }
    public void setMaterialDeposited(Boolean materialDeposited) { this.materialDeposited = materialDeposited; }
    public Boolean getMaterialPicked() { return materialPicked; }
    public void setMaterialPicked(Boolean materialPicked) { this.materialPicked = materialPicked; }
    public Date getDepositTime() { return depositTime; }
    public void setDepositTime(Date depositTime) { this.depositTime = depositTime; }
    public String getCancelRequestBy() { return cancelRequestBy; }
    public void setCancelRequestBy(String cancelRequestBy) { this.cancelRequestBy = cancelRequestBy; }
    public Date getExtendDeadline() { return extendDeadline; }
    public void setExtendDeadline(Date extendDeadline) { this.extendDeadline = extendDeadline; }
    public Integer getTakerPoints() { return takerPoints; }
    public void setTakerPoints(Integer takerPoints) { this.takerPoints = takerPoints; }
    public Integer getFeePoints() { return feePoints; }
    public void setFeePoints(Integer feePoints) { this.feePoints = feePoints; }
    public Integer getRefundPoints() { return refundPoints; }
    public void setRefundPoints(Integer refundPoints) { this.refundPoints = refundPoints; }
    public String getFinishType() { return finishType; }
    public void setFinishType(String finishType) { this.finishType = finishType; }
    public Date getFinishTime() { return finishTime; }
    public void setFinishTime(Date finishTime) { this.finishTime = finishTime; }
    public String getCloseReason() { return closeReason; }
    public void setCloseReason(String closeReason) { this.closeReason = closeReason; }
    public Integer getApplyCount() { return applyCount; }
    public void setApplyCount(Integer applyCount) { this.applyCount = applyCount; }
}
