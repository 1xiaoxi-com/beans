package com.ruoyi.system.service;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 支付网关（PRD 7.5.1、7.5.2）。实现在 framework 模块，调用微信支付 API v3；充值服务只依赖本接口。
 */
public interface ICraftPayGateway
{
    /** 配置齐全、私钥可读时才启用；未启用时充值页保持「暂未开放」 */
    boolean isEnabled();

    /** JSAPI 下单，返回 wx.requestPayment 需要的 timeStamp、nonceStr、package、signType、paySign */
    Map<String, String> prepay(String openid, String outTradeNo, String description, BigDecimal amount, int expireMinutes);

    /** 按商户订单号查单：返回 trade_state（SUCCESS / NOTPAY / CLOSED / PAYERROR 等）、transaction_id、success_time；查不到时返回 null */
    Map<String, String> query(String outTradeNo);

    /** 关闭未支付订单，失败时返回 false（例如订单已支付） */
    boolean close(String outTradeNo);

    /** 申请原路退款，返回微信退款状态（SUCCESS / PROCESSING / ABNORMAL / CLOSED）；同一退款单号重复申请不会重复退 */
    String refund(String transactionId, String outRefundNo, BigDecimal refundAmount, BigDecimal totalAmount, String reason);

    /** 按商户退款单号查退款，返回微信退款状态（SUCCESS / PROCESSING / ABNORMAL / CLOSED）；查不到时返回 null */
    String queryRefund(String outRefundNo);

    /** 校验并解密支付或退款回调，签名不对时抛出异常 */
    Map<String, Object> verifyNotify(String timestamp, String nonce, String signature, String serial, String rawBody);
}
