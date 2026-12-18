package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/** 榜单条目：实时榜单或存档。 */
public class CraftRankEntry extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long archiveId;
    private String periodType;
    private String periodKey;
    private String board;
    private Integer rankNo;
    private Long memberId;
    private String memberNo;
    private String nickname;
    private String avatar;
    private String titleName;
    private String titleColor;
    private Integer expValue;
    private Integer doneCount;
    private Integer rewardPoints;
    private String rewardStatus;
    private String rewardBy;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date rewardTime;

    public Long getArchiveId() { return archiveId; }
    public void setArchiveId(Long archiveId) { this.archiveId = archiveId; }
    public String getPeriodType() { return periodType; }
    public void setPeriodType(String periodType) { this.periodType = periodType; }
    public String getPeriodKey() { return periodKey; }
    public void setPeriodKey(String periodKey) { this.periodKey = periodKey; }
    public String getBoard() { return board; }
    public void setBoard(String board) { this.board = board; }
    public Integer getRankNo() { return rankNo; }
    public void setRankNo(Integer rankNo) { this.rankNo = rankNo; }
    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }
    public String getMemberNo() { return memberNo; }
    public void setMemberNo(String memberNo) { this.memberNo = memberNo; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }
    public String getTitleName() { return titleName; }
    public void setTitleName(String titleName) { this.titleName = titleName; }
    public String getTitleColor() { return titleColor; }
    public void setTitleColor(String titleColor) { this.titleColor = titleColor; }
    public Integer getExpValue() { return expValue; }
    public void setExpValue(Integer expValue) { this.expValue = expValue; }
    public Integer getDoneCount() { return doneCount; }
    public void setDoneCount(Integer doneCount) { this.doneCount = doneCount; }
    public Integer getRewardPoints() { return rewardPoints; }
    public void setRewardPoints(Integer rewardPoints) { this.rewardPoints = rewardPoints; }
    public String getRewardStatus() { return rewardStatus; }
    public void setRewardStatus(String rewardStatus) { this.rewardStatus = rewardStatus; }
    public String getRewardBy() { return rewardBy; }
    public void setRewardBy(String rewardBy) { this.rewardBy = rewardBy; }
    public Date getRewardTime() { return rewardTime; }
    public void setRewardTime(Date rewardTime) { this.rewardTime = rewardTime; }
}
