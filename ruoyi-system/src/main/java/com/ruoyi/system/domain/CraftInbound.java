package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/** 网购记录。 */
public class CraftInbound extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long inboundId;

    @Excel(name = "购买物品")
    private String itemName;

    @Excel(name = "店铺名称")
    private String storeName;

    @Excel(name = "店铺类型", readConverterExp = "CRAFT=手作店,NAIL=美甲店")
    private String storeType;

    @Excel(name = "数量")
    private BigDecimal quantity;

    @Excel(name = "总金额")
    private BigDecimal totalAmount;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "购买时间", dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date purchaseTime;

    @Excel(name = "备注")
    private String remark;

    @Excel(name = "记录人")
    private String createBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "记录时间", dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    public Long getInboundId() { return inboundId; }
    public void setInboundId(Long inboundId) { this.inboundId = inboundId; }
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public String getStoreName() { return storeName; }
    public void setStoreName(String storeName) { this.storeName = storeName; }
    public String getStoreType() { return storeType; }
    public void setStoreType(String storeType) { this.storeType = storeType; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public Date getPurchaseTime() { return purchaseTime; }
    public void setPurchaseTime(Date purchaseTime) { this.purchaseTime = purchaseTime; }
    @Override public String getRemark() { return remark; }
    @Override public void setRemark(String remark) { this.remark = remark; }
    @Override public String getCreateBy() { return createBy; }
    @Override public void setCreateBy(String createBy) { this.createBy = createBy; }
    @Override public Date getCreateTime() { return createTime; }
    @Override public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
