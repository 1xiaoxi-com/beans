package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/** 称号定义（PRD 7.8.2）。 */
public class CraftTitle extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    public static final String LEVEL = "LEVEL";
    public static final String HONOR = "HONOR";
    public static final String ASSIGNED = "ASSIGNED";

    private Long titleId;
    private String name;
    private String type;
    private String color;
    private Integer expThreshold;
    private String board;
    private String period;
    private Integer validDays;
    private String status;
    private Integer sortOrder;
    private Integer holderCount;

    public Long getTitleId() { return titleId; }
    public void setTitleId(Long titleId) { this.titleId = titleId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public Integer getExpThreshold() { return expThreshold; }
    public void setExpThreshold(Integer expThreshold) { this.expThreshold = expThreshold; }
    public String getBoard() { return board; }
    public void setBoard(String board) { this.board = board; }
    public String getPeriod() { return period; }
    public void setPeriod(String period) { this.period = period; }
    public Integer getValidDays() { return validDays; }
    public void setValidDays(Integer validDays) { this.validDays = validDays; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public Integer getHolderCount() { return holderCount; }
    public void setHolderCount(Integer holderCount) { this.holderCount = holderCount; }
}
