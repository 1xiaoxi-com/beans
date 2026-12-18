package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/** 会员站内消息（PRD 7.12）。 */
public class CraftMessage extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    public static final String BALANCE = "BALANCE";
    public static final String POINTS = "POINTS";
    public static final String REBATE = "REBATE";
    public static final String BOUNTY = "BOUNTY";
    public static final String EXCHANGE = "EXCHANGE";

    private Long messageId;
    private Long memberId;
    private String type;
    private String title;
    private String content;
    private String linkUrl;
    private Boolean readFlag;

    public Long getMessageId() { return messageId; }
    public void setMessageId(Long messageId) { this.messageId = messageId; }
    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getLinkUrl() { return linkUrl; }
    public void setLinkUrl(String linkUrl) { this.linkUrl = linkUrl; }
    public Boolean getReadFlag() { return readFlag; }
    public void setReadFlag(Boolean readFlag) { this.readFlag = readFlag; }
}
