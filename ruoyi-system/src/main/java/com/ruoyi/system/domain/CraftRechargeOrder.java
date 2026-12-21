package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/** 充值订单，微信支付回调后入账。 */
public class CraftRechargeOrder extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    public static final String PENDING_STATUS = "PENDING";
    public static final String PAID_STATUS = "PAID";
    public static final String CLOSED_STATUS = "CLOSED";

    private Long orderId;
    @Excel(name = "充值单号")
    private String orderNo;
    private Long memberId;
    @Excel(name = "会员号")
    private String memberNo;
    @Excel(name = "会员昵称")
    private String memberNickname;
    private Long packageId;
    @Excel(name = "实付金额")
    private BigDecimal amount;
    @Excel(name = "赠送余额")
    private BigDecimal giftAmount;
    @Excel(name = "赠送积分")
    private Integer giftPoints;
    @Excel(name = "状态", readConverterExp = "PENDING=待支付,PAID=已支付,CLOSED=已关闭")
    private String status;
    @Excel(name = "支付凭证/渠道")
    private String transactionId;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "支付时间", dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date payTime;
    @Excel(name = "已提现退款")
    private BigDecimal refundedAmount;
    @Excel(name = "已扣回积分")
    private Integer clawedPoints;

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }
    public String getMemberNo() { return memberNo; }
    public void setMemberNo(String memberNo) { this.memberNo = memberNo; }
    public String getMemberNickname() { return memberNickname; }
    public void setMemberNickname(String memberNickname) { this.memberNickname = memberNickname; }
    public Long getPackageId() { return packageId; }
    public void setPackageId(Long packageId) { this.packageId = packageId; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public BigDecimal getGiftAmount() { return giftAmount; }
    public void setGiftAmount(BigDecimal giftAmount) { this.giftAmount = giftAmount; }
    public Integer getGiftPoints() { return giftPoints; }
    public void setGiftPoints(Integer giftPoints) { this.giftPoints = giftPoints; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }
    public Date getPayTime() { return payTime; }
    public void setPayTime(Date payTime) { this.payTime = payTime; }
    public BigDecimal getRefundedAmount() { return refundedAmount; }
    public void setRefundedAmount(BigDecimal refundedAmount) { this.refundedAmount = refundedAmount; }
    public Integer getClawedPoints() { return clawedPoints; }
    public void setClawedPoints(Integer clawedPoints) { this.clawedPoints = clawedPoints; }
}
