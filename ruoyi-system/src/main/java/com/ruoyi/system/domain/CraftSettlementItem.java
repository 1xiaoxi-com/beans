package com.ruoyi.system.domain;

import java.math.BigDecimal;

/** 消费单套餐明细，保存结算时的套餐快照。 */
public class CraftSettlementItem
{
    private Long itemId;
    private Long settleId;
    private Long packageId;
    private String packageName;
    private String bizType;
    private String matchType;
    private Integer durationMinutes;
    private BigDecimal storedPrice;
    private Integer points;

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }
    public Long getSettleId() { return settleId; }
    public void setSettleId(Long settleId) { this.settleId = settleId; }
    public Long getPackageId() { return packageId; }
    public void setPackageId(Long packageId) { this.packageId = packageId; }
    public String getPackageName() { return packageName; }
    public void setPackageName(String packageName) { this.packageName = packageName; }
    public String getBizType() { return bizType; }
    public void setBizType(String bizType) { this.bizType = bizType; }
    public String getMatchType() { return matchType; }
    public void setMatchType(String matchType) { this.matchType = matchType; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
    public BigDecimal getStoredPrice() { return storedPrice; }
    public void setStoredPrice(BigDecimal storedPrice) { this.storedPrice = storedPrice; }
    public Integer getPoints() { return points; }
    public void setPoints(Integer points) { this.points = points; }
}
