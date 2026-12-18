package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/** 悬赏接单申请。 */
public class CraftBountyApply extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    public static final String APPLIED = "APPLIED";
    public static final String SELECTED = "SELECTED";
    public static final String UNSELECTED = "UNSELECTED";
    public static final String WITHDRAWN = "WITHDRAWN";
    public static final String ABANDONED = "ABANDONED";

    private Long applyId;
    private Long bountyId;
    private Long memberId;
    private String memberNo;
    private String memberNickname;
    private String memberAvatar;
    private String memberTitle;
    private String memberTitleColor;
    private Integer creditScore;
    private Integer doneCount;
    private String note;
    private String status;

    public Long getApplyId() { return applyId; }
    public void setApplyId(Long applyId) { this.applyId = applyId; }
    public Long getBountyId() { return bountyId; }
    public void setBountyId(Long bountyId) { this.bountyId = bountyId; }
    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }
    public String getMemberNo() { return memberNo; }
    public void setMemberNo(String memberNo) { this.memberNo = memberNo; }
    public String getMemberNickname() { return memberNickname; }
    public void setMemberNickname(String memberNickname) { this.memberNickname = memberNickname; }
    public String getMemberAvatar() { return memberAvatar; }
    public void setMemberAvatar(String memberAvatar) { this.memberAvatar = memberAvatar; }
    public String getMemberTitle() { return memberTitle; }
    public void setMemberTitle(String memberTitle) { this.memberTitle = memberTitle; }
    public String getMemberTitleColor() { return memberTitleColor; }
    public void setMemberTitleColor(String memberTitleColor) { this.memberTitleColor = memberTitleColor; }
    public Integer getCreditScore() { return creditScore; }
    public void setCreditScore(Integer creditScore) { this.creditScore = creditScore; }
    public Integer getDoneCount() { return doneCount; }
    public void setDoneCount(Integer doneCount) { this.doneCount = doneCount; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
