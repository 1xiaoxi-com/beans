package com.ruoyi.system.domain;

import java.math.BigDecimal;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/** 余额流水。 */
public class CraftBalanceLog extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long logId;
    private Long memberId;
    @Excel(name = "会员号", sort = 1)
    private String memberNo;
    @Excel(name = "昵称", sort = 2)
    private String memberNickname;
    private String bizType;
    @Excel(name = "业务单号", sort = 4)
    private String bizNo;
    @Excel(name = "本金变动", sort = 5)
    private BigDecimal changePrincipal;
    @Excel(name = "赠送金变动", sort = 6)
    private BigDecimal changeGift;
    @Excel(name = "返利金变动", sort = 7)
    private BigDecimal changeRebate;
    @Excel(name = "变动后本金", sort = 8)
    private BigDecimal principalAfter;
    @Excel(name = "变动后赠送金", sort = 9)
    private BigDecimal giftAfter;
    @Excel(name = "变动后返利金", sort = 10)
    private BigDecimal rebateAfter;
    @Excel(name = "类型", sort = 3)
    private String title;
    @Excel(name = "操作人", sort = 11)
    private String operator;
    @Excel(name = "备注", sort = 12)
    private String remark;
    /** 导出用：流水时间，与 createTime 相同（ExcelUtil 只读取字段上的注解） */
    @Excel(name = "时间", sort = 13, width = 20, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private java.util.Date logTime;

    public Long getLogId() { return logId; }
    public void setLogId(Long logId) { this.logId = logId; }
    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }
    public String getMemberNo() { return memberNo; }
    public void setMemberNo(String memberNo) { this.memberNo = memberNo; }
    public String getMemberNickname() { return memberNickname; }
    public void setMemberNickname(String memberNickname) { this.memberNickname = memberNickname; }
    public String getBizType() { return bizType; }
    public void setBizType(String bizType) { this.bizType = bizType; }
    public String getBizNo() { return bizNo; }
    public void setBizNo(String bizNo) { this.bizNo = bizNo; }
    public BigDecimal getChangePrincipal() { return changePrincipal; }
    public void setChangePrincipal(BigDecimal changePrincipal) { this.changePrincipal = changePrincipal; }
    public BigDecimal getChangeGift() { return changeGift; }
    public void setChangeGift(BigDecimal changeGift) { this.changeGift = changeGift; }
    public BigDecimal getChangeRebate() { return changeRebate; }
    public void setChangeRebate(BigDecimal changeRebate) { this.changeRebate = changeRebate; }
    public BigDecimal getPrincipalAfter() { return principalAfter; }
    public void setPrincipalAfter(BigDecimal principalAfter) { this.principalAfter = principalAfter; }
    public BigDecimal getGiftAfter() { return giftAfter; }
    public void setGiftAfter(BigDecimal giftAfter) { this.giftAfter = giftAfter; }
    public BigDecimal getRebateAfter() { return rebateAfter; }
    public void setRebateAfter(BigDecimal rebateAfter) { this.rebateAfter = rebateAfter; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public java.util.Date getLogTime() { return logTime; }
    public void setLogTime(java.util.Date logTime) { this.logTime = logTime; }
}
