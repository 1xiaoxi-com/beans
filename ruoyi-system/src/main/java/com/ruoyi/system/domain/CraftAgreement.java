package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/** 协议正文。 */
public class CraftAgreement extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private String code;
    private String title;
    private String content;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
}
