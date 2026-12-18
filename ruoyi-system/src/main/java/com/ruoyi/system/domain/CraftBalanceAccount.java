package com.ruoyi.system.domain;

import java.math.BigDecimal;

/** 余额账户：本金、赠送金、返利金分开记账。 */
public class CraftBalanceAccount
{
    private Long memberId;
    private BigDecimal principal;
    private BigDecimal gift;
    private BigDecimal rebate;
    private BigDecimal withdrawFrozen;
    private BigDecimal giftUsed;
    private Integer version;

    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }
    public BigDecimal getPrincipal() { return principal; }
    public void setPrincipal(BigDecimal principal) { this.principal = principal; }
    public BigDecimal getGift() { return gift; }
    public void setGift(BigDecimal gift) { this.gift = gift; }
    public BigDecimal getRebate() { return rebate; }
    public void setRebate(BigDecimal rebate) { this.rebate = rebate; }
    public BigDecimal getWithdrawFrozen() { return withdrawFrozen; }
    public void setWithdrawFrozen(BigDecimal withdrawFrozen) { this.withdrawFrozen = withdrawFrozen; }
    public BigDecimal getGiftUsed() { return giftUsed; }
    public void setGiftUsed(BigDecimal giftUsed) { this.giftUsed = giftUsed; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
}
