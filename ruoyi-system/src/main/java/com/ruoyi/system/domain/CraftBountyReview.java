package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/** 悬赏互评。 */
public class CraftBountyReview extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long reviewId;
    private Long bountyId;
    private Long reviewerId;
    private Long revieweeId;
    private String reviewerRole;
    private Integer stars;
    private String tags;

    public Long getReviewId() { return reviewId; }
    public void setReviewId(Long reviewId) { this.reviewId = reviewId; }
    public Long getBountyId() { return bountyId; }
    public void setBountyId(Long bountyId) { this.bountyId = bountyId; }
    public Long getReviewerId() { return reviewerId; }
    public void setReviewerId(Long reviewerId) { this.reviewerId = reviewerId; }
    public Long getRevieweeId() { return revieweeId; }
    public void setRevieweeId(Long revieweeId) { this.revieweeId = revieweeId; }
    public String getReviewerRole() { return reviewerRole; }
    public void setReviewerRole(String reviewerRole) { this.reviewerRole = reviewerRole; }
    public Integer getStars() { return stars; }
    public void setStars(Integer stars) { this.stars = stars; }
    public String getTags() { return tags; }
    public void setTags(String tags) { this.tags = tags; }
}
