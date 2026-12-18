package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonIgnore;

public class CraftTableSeat extends BaseEntity
{
    private static final long serialVersionUID = 1L;
    private Long seatId;
    private Long floorId;
    private String floorName;
    private Long areaId;
    private String areaName;
    private String bizType;
    private String seatName;
    private Integer x;
    private Integer y;
    private Integer rotation;
    private Integer width;
    private Integer height;
    private Integer capacity;
    private Boolean enabled;
    private String status;
    private Date plannedEndAt;

    public Long getSeatId() { return seatId; }
    public void setSeatId(Long seatId) { this.seatId = seatId; }
    public Long getFloorId() { return floorId; }
    public void setFloorId(Long floorId) { this.floorId = floorId; }
    public String getFloorName() { return floorName; }
    public void setFloorName(String floorName) { this.floorName = floorName; }
    public Long getAreaId() { return areaId; }
    public void setAreaId(Long areaId) { this.areaId = areaId; }
    public String getAreaName() { return areaName; }
    public void setAreaName(String areaName) { this.areaName = areaName; }
    public String getBizType() { return bizType; }
    public void setBizType(String bizType) { this.bizType = bizType; }
    public String getSeatName() { return seatName; }
    public void setSeatName(String seatName) { this.seatName = seatName; }
    public Integer getX() { return x; }
    public void setX(Integer x) { this.x = x; }
    public Integer getY() { return y; }
    public void setY(Integer y) { this.y = y; }
    public Integer getRotation() { return rotation; }
    public void setRotation(Integer rotation) { this.rotation = rotation; }
    public Integer getWidth() { return width; }
    public void setWidth(Integer width) { this.width = width; }
    public Integer getHeight() { return height; }
    public void setHeight(Integer height) { this.height = height; }
    public Integer getCapacity() { return capacity; }
    public void setCapacity(Integer capacity) { this.capacity = capacity; }
    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getPlannedEndTime() { return plannedEndAt == null ? null : plannedEndAt.getTime(); }
    @JsonIgnore
    public Date getPlannedEndAt() { return plannedEndAt; }
    public void setPlannedEndAt(Date plannedEndAt) { this.plannedEndAt = plannedEndAt; }
}
