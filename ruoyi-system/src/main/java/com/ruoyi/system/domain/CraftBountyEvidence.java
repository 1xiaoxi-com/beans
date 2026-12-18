package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/** 申诉陈述与证据。 */
public class CraftBountyEvidence extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long evidenceId;
    private Long appealId;
    private Long memberId;
    private String role;
    private String content;
    private String images;

    public Long getEvidenceId() { return evidenceId; }
    public void setEvidenceId(Long evidenceId) { this.evidenceId = evidenceId; }
    public Long getAppealId() { return appealId; }
    public void setAppealId(Long appealId) { this.appealId = appealId; }
    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getImages() { return images; }
    public void setImages(String images) { this.images = images; }
}
