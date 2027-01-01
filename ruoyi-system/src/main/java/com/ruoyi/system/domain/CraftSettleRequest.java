package com.ruoyi.system.domain;

import java.util.List;

/** 结束台位并结算的请求。packageIds 为空表示采用系统匹配结果。memberCode 是储值扣款时顾客新出示的会员码，不带则核对操作员的扫码凭证。 */
public class CraftSettleRequest
{
    private Long seatId;
    private Long sessionId;
    private Long memberId;
    private String memberCode;
    private List<Long> packageIds;
    private String changeReason;
    private String payChannel;
    private Boolean allowMixed;
    private Long memberCouponId;
    private String remark;

    public Long getSeatId() { return seatId; }
    public void setSeatId(Long seatId) { this.seatId = seatId; }
    public Long getSessionId() { return sessionId; }
    public void setSessionId(Long sessionId) { this.sessionId = sessionId; }
    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }
    public String getMemberCode() { return memberCode; }
    public void setMemberCode(String memberCode) { this.memberCode = memberCode; }
    public List<Long> getPackageIds() { return packageIds; }
    public void setPackageIds(List<Long> packageIds) { this.packageIds = packageIds; }
    public String getChangeReason() { return changeReason; }
    public void setChangeReason(String changeReason) { this.changeReason = changeReason; }
    public String getPayChannel() { return payChannel; }
    public void setPayChannel(String payChannel) { this.payChannel = payChannel; }
    public Boolean getAllowMixed() { return allowMixed; }
    public void setAllowMixed(Boolean allowMixed) { this.allowMixed = allowMixed; }
    public Long getMemberCouponId() { return memberCouponId; }
    public void setMemberCouponId(Long memberCouponId) { this.memberCouponId = memberCouponId; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
