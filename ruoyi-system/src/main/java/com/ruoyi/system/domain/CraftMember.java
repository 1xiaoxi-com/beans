package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Sensitive;
import com.ruoyi.common.core.domain.BaseEntity;
import com.ruoyi.common.enums.DesensitizedType;

/** 小程序用户（微信登录）。 */
public class CraftMember extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    public static final String STATUS_NORMAL = "0";
    public static final String STATUS_DISABLED = "1";

    private Long memberId;
    private String memberNo;
    private String openid;
    private String unionid;
    private String nickname;
    private String avatar;

    @Sensitive(desensitizedType = DesensitizedType.PHONE)
    private String phone;

    private String countryCode;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date phoneBindTime;

    /** 注册来源：INVITE / STORE_QR / SHARE / DIRECT */
    private String registerSource;
    private String registerScene;

    /** 列表展示：邀请人、余额、积分 */
    private String inviterNo;
    private String inviterNickname;
    private BigDecimal balance;
    private Integer creditScore;
    private Date bannedUntil;
    private Integer defaultCount;
    private Long wornTitleId;
    private Integer points;
    /** 列表展示：佩戴的称号（未佩戴时为最高等级称号）、累计消费（储值扣款合计，不含已撤销） */
    private String titleName;
    private BigDecimal totalConsume;
    private Integer settleCount;

    private String status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastLoginTime;

    private String lastLoginIp;

    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }
    public String getMemberNo() { return memberNo; }
    public void setMemberNo(String memberNo) { this.memberNo = memberNo; }
    public String getRegisterSource() { return registerSource; }
    public void setRegisterSource(String registerSource) { this.registerSource = registerSource; }
    public String getRegisterScene() { return registerScene; }
    public void setRegisterScene(String registerScene) { this.registerScene = registerScene; }
    public String getInviterNo() { return inviterNo; }
    public void setInviterNo(String inviterNo) { this.inviterNo = inviterNo; }
    public String getInviterNickname() { return inviterNickname; }
    public void setInviterNickname(String inviterNickname) { this.inviterNickname = inviterNickname; }
    public Integer getCreditScore() { return creditScore; }
    public void setCreditScore(Integer creditScore) { this.creditScore = creditScore; }
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    public Date getBannedUntil() { return bannedUntil; }
    public void setBannedUntil(Date bannedUntil) { this.bannedUntil = bannedUntil; }
    public Integer getDefaultCount() { return defaultCount; }
    public void setDefaultCount(Integer defaultCount) { this.defaultCount = defaultCount; }
    public Long getWornTitleId() { return wornTitleId; }
    public void setWornTitleId(Long wornTitleId) { this.wornTitleId = wornTitleId; }
    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }
    public String getTitleName() { return titleName; }
    public void setTitleName(String titleName) { this.titleName = titleName; }
    public BigDecimal getTotalConsume() { return totalConsume; }
    public void setTotalConsume(BigDecimal totalConsume) { this.totalConsume = totalConsume; }
    public Integer getSettleCount() { return settleCount; }
    public void setSettleCount(Integer settleCount) { this.settleCount = settleCount; }
    public Integer getPoints() { return points; }
    public void setPoints(Integer points) { this.points = points; }
    public String getOpenid() { return openid; }
    public void setOpenid(String openid) { this.openid = openid; }
    public String getUnionid() { return unionid; }
    public void setUnionid(String unionid) { this.unionid = unionid; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getCountryCode() { return countryCode; }
    public void setCountryCode(String countryCode) { this.countryCode = countryCode; }
    public Date getPhoneBindTime() { return phoneBindTime; }
    public void setPhoneBindTime(Date phoneBindTime) { this.phoneBindTime = phoneBindTime; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Date getLastLoginTime() { return lastLoginTime; }
    public void setLastLoginTime(Date lastLoginTime) { this.lastLoginTime = lastLoginTime; }
    public String getLastLoginIp() { return lastLoginIp; }
    public void setLastLoginIp(String lastLoginIp) { this.lastLoginIp = lastLoginIp; }
}
