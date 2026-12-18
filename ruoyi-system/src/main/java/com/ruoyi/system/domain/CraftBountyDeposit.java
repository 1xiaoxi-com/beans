package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/** 悬赏寄存记录：成品寄存、交付，材料寄存、领取。 */
public class CraftBountyDeposit extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long depositId;
    private Long bountyId;
    private String kind;
    private Long memberId;
    private String memberNo;
    private String memberNickname;
    private String images;
    private String remark;
    private String operator;

    public Long getDepositId() { return depositId; }
    public void setDepositId(Long depositId) { this.depositId = depositId; }
    public Long getBountyId() { return bountyId; }
    public void setBountyId(Long bountyId) { this.bountyId = bountyId; }
    public String getKind() { return kind; }
    public void setKind(String kind) { this.kind = kind; }
    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }
    public String getMemberNo() { return memberNo; }
    public void setMemberNo(String memberNo) { this.memberNo = memberNo; }
    public String getMemberNickname() { return memberNickname; }
    public void setMemberNickname(String memberNickname) { this.memberNickname = memberNickname; }
    public String getImages() { return images; }
    public void setImages(String images) { this.images = images; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }
}
