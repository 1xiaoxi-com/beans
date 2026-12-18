package com.ruoyi.system.domain;

import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/** 积分流水。 */
public class CraftPointsLog extends BaseEntity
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
    @Excel(name = "积分变动", sort = 5)
    private Integer changeAvailable;
    private Integer changeFrozen;
    @Excel(name = "变动后可用积分", sort = 6)
    private Integer availableAfter;
    private Integer frozenAfter;
    @Excel(name = "类型", sort = 3)
    private String title;
    @Excel(name = "操作人", sort = 7)
    private String operator;
    @Excel(name = "备注", sort = 8)
    private String remark;
    /** 导出用：流水时间，与 createTime 相同（ExcelUtil 只读取字段上的注解） */
    @Excel(name = "时间", sort = 9, width = 20, dateFormat = "yyyy-MM-dd HH:mm:ss")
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
    public Integer getChangeAvailable() { return changeAvailable; }
    public void setChangeAvailable(Integer changeAvailable) { this.changeAvailable = changeAvailable; }
    public Integer getChangeFrozen() { return changeFrozen; }
    public void setChangeFrozen(Integer changeFrozen) { this.changeFrozen = changeFrozen; }
    public Integer getAvailableAfter() { return availableAfter; }
    public void setAvailableAfter(Integer availableAfter) { this.availableAfter = availableAfter; }
    public Integer getFrozenAfter() { return frozenAfter; }
    public void setFrozenAfter(Integer frozenAfter) { this.frozenAfter = frozenAfter; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public java.util.Date getLogTime() { return logTime; }
    public void setLogTime(java.util.Date logTime) { this.logTime = logTime; }
}
