package com.ruoyi.system.domain;


/** 积分账户。 */
public class CraftPointsAccount
{
    private Long memberId;
    private Integer available;
    private Integer frozen;
    private Integer totalEarned;
    private Integer version;

    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }
    public Integer getAvailable() { return available; }
    public void setAvailable(Integer available) { this.available = available; }
    public Integer getFrozen() { return frozen; }
    public void setFrozen(Integer frozen) { this.frozen = frozen; }
    public Integer getTotalEarned() { return totalEarned; }
    public void setTotalEarned(Integer totalEarned) { this.totalEarned = totalEarned; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
}
