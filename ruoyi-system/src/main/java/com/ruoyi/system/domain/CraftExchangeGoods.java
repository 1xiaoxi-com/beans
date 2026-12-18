package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/** 积分兑换商品（PRD 7.9）。 */
public class CraftExchangeGoods extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    public static final String STATUS_ON = "0";

    private Long goodsId;
    private String name;
    private String image;
    private Integer points;
    private Integer stock;
    /** 每人限兑数量，0 为不限 */
    private Integer limitPerMember;
    private String status;
    private Integer sortOrder;
    /** 统计：待领取数量、已领取数量 */
    private Integer pendingCount;
    private Integer pickedCount;

    public Long getGoodsId() { return goodsId; }
    public void setGoodsId(Long goodsId) { this.goodsId = goodsId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }
    public Integer getPoints() { return points; }
    public void setPoints(Integer points) { this.points = points; }
    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }
    public Integer getLimitPerMember() { return limitPerMember; }
    public void setLimitPerMember(Integer limitPerMember) { this.limitPerMember = limitPerMember; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public Integer getPendingCount() { return pendingCount; }
    public void setPendingCount(Integer pendingCount) { this.pendingCount = pendingCount; }
    public Integer getPickedCount() { return pickedCount; }
    public void setPickedCount(Integer pickedCount) { this.pickedCount = pickedCount; }
}
