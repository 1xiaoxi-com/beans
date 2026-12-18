package com.ruoyi.system.domain;

import java.util.List;

/**
 * 台位布局保存请求：整棵树 upsert，同时携带本次编辑中被移除、需要软删除的台位与区域。
 */
public class CraftTableLayoutRequest
{
    private List<CraftTableFloor> floors;
    private List<Long> deletedSeatIds;
    private List<Long> deletedAreaIds;

    public List<CraftTableFloor> getFloors() { return floors; }
    public void setFloors(List<CraftTableFloor> floors) { this.floors = floors; }
    public List<Long> getDeletedSeatIds() { return deletedSeatIds; }
    public void setDeletedSeatIds(List<Long> deletedSeatIds) { this.deletedSeatIds = deletedSeatIds; }
    public List<Long> getDeletedAreaIds() { return deletedAreaIds; }
    public void setDeletedAreaIds(List<Long> deletedAreaIds) { this.deletedAreaIds = deletedAreaIds; }
}
