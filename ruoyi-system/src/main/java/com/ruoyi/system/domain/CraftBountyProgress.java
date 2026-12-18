package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/** 悬赏制作进度，提交后不可修改。 */
public class CraftBountyProgress extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long progressId;
    private Long bountyId;
    private Long memberId;
    private String images;
    private Integer percent;
    private String note;

    public Long getProgressId() { return progressId; }
    public void setProgressId(Long progressId) { this.progressId = progressId; }
    public Long getBountyId() { return bountyId; }
    public void setBountyId(Long bountyId) { this.bountyId = bountyId; }
    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }
    public String getImages() { return images; }
    public void setImages(String images) { this.images = images; }
    public Integer getPercent() { return percent; }
    public void setPercent(Integer percent) { this.percent = percent; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
