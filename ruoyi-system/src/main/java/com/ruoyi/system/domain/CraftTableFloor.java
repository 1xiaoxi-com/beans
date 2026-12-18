package com.ruoyi.system.domain;

import java.util.List;

public class CraftTableFloor
{
    private Long floorId;
    private String floorName;
    private Integer floorNo;
    private List<CraftTableArea> areas;

    public Long getFloorId() { return floorId; }
    public void setFloorId(Long floorId) { this.floorId = floorId; }
    public String getFloorName() { return floorName; }
    public void setFloorName(String floorName) { this.floorName = floorName; }
    public Integer getFloorNo() { return floorNo; }
    public void setFloorNo(Integer floorNo) { this.floorNo = floorNo; }
    public List<CraftTableArea> getAreas() { return areas; }
    public void setAreas(List<CraftTableArea> areas) { this.areas = areas; }
}
