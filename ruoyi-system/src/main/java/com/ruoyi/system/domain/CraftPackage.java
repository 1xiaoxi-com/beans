package com.ruoyi.system.domain;

import java.math.BigDecimal;
import com.ruoyi.common.core.domain.BaseEntity;

/** 小程序团购套餐。 */
public class CraftPackage extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    public static final String BIZ_BEAD = "BEAD";
    public static final String BIZ_NAIL = "NAIL";
    public static final String MATCH_DURATION = "DURATION";
    public static final String MATCH_MANUAL = "MANUAL";
    public static final String STATUS_ON = "0";
    public static final String STATUS_OFF = "1";

    private Long packageId;
    private String packageName;
    private String bizType;
    private String matchType;
    private Integer durationMinutes;
    private BigDecimal storedPrice;
    private BigDecimal platformPrice;
    private Integer points;
    private String cover;
    private String description;
    private String status;
    private Integer sortOrder;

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
    public BigDecimal getPlatformPrice() { return platformPrice; }
    public void setPlatformPrice(BigDecimal platformPrice) { this.platformPrice = platformPrice; }
    public Integer getPoints() { return points; }
    public void setPoints(Integer points) { this.points = points; }
    public String getCover() { return cover; }
    public void setCover(String cover) { this.cover = cover; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
