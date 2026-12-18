package com.ruoyi.system.domain;

import java.util.List;

public class CraftTableArea
{
    private Long areaId;
    private Long floorId;
    private String areaName;
    /** 业务类型：BEAD 拼豆 / NAIL 美甲，决定结算时按时长匹配还是手动选择套餐 */
    private String bizType;
    private Integer sortOrder;
    private List<CraftTableSeat> seats;

    public Long getAreaId() { return areaId; }
    public void setAreaId(Long areaId) { this.areaId = areaId; }
    public Long getFloorId() { return floorId; }
    public void setFloorId(Long floorId) { this.floorId = floorId; }
    public String getAreaName() { return areaName; }
    public void setAreaName(String areaName) { this.areaName = areaName; }
    public String getBizType() { return bizType; }
    public void setBizType(String bizType) { this.bizType = bizType; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public List<CraftTableSeat> getSeats() { return seats; }
    public void setSeats(List<CraftTableSeat> seats) { this.seats = seats; }
}
