package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/** 会员已获得的称号。 */
public class CraftMemberTitle extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long memberId;
    private String memberNo;
    private String memberNickname;
    private Long titleId;
    private String titleName;
    private String type;
    private String color;
    private String source;
    private String periodKey;
    private String grantBy;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date grantTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date expireTime;
    private Boolean revoked;
    private Boolean worn;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }
    public String getMemberNo() { return memberNo; }
    public void setMemberNo(String memberNo) { this.memberNo = memberNo; }
    public String getMemberNickname() { return memberNickname; }
    public void setMemberNickname(String memberNickname) { this.memberNickname = memberNickname; }
    public Long getTitleId() { return titleId; }
    public void setTitleId(Long titleId) { this.titleId = titleId; }
    public String getTitleName() { return titleName; }
    public void setTitleName(String titleName) { this.titleName = titleName; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getPeriodKey() { return periodKey; }
    public void setPeriodKey(String periodKey) { this.periodKey = periodKey; }
    public String getGrantBy() { return grantBy; }
    public void setGrantBy(String grantBy) { this.grantBy = grantBy; }
    public Date getGrantTime() { return grantTime; }
    public void setGrantTime(Date grantTime) { this.grantTime = grantTime; }
    public Date getExpireTime() { return expireTime; }
    public void setExpireTime(Date expireTime) { this.expireTime = expireTime; }
    public Boolean getRevoked() { return revoked; }
    public void setRevoked(Boolean revoked) { this.revoked = revoked; }
    public Boolean getWorn() { return worn; }
    public void setWorn(Boolean worn) { this.worn = worn; }
}
