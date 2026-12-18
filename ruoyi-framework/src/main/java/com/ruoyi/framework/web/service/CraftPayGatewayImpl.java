package com.ruoyi.framework.web.service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.system.service.ICraftPayGateway;

/** 支付网关实现：把 WxPayService 的原始响应整理成业务层需要的简单结构。 */
@Service
public class CraftPayGatewayImpl implements ICraftPayGateway
{
    @Autowired
    private WxPayService wxPayService;

    @Override
    public boolean isEnabled() { return wxPayService.isEnabled(); }

    @Override
    public Map<String, String> prepay(String openid, String outTradeNo, String description, BigDecimal amount, int expireMinutes)
    {
        return wxPayService.prepay(openid, outTradeNo, description, amount, expireMinutes);
    }

    @Override
    public Map<String, String> query(String outTradeNo)
    {
        WxPayService.Resp resp = wxPayService.queryByOutTradeNo(outTradeNo);
        if (resp.status() != 200) return null;
        JSONObject body = resp.body();
        Map<String, String> result = new HashMap<>();
        result.put("tradeState", body.getString("trade_state"));
        result.put("transactionId", body.getString("transaction_id"));
        result.put("successTime", body.getString("success_time"));
        JSONObject amount = body.getJSONObject("amount");
        if (amount != null && amount.getLong("total") != null) result.put("totalFen", String.valueOf(amount.getLong("total")));
        return result;
    }

    @Override
    public boolean close(String outTradeNo)
    {
        int status = wxPayService.close(outTradeNo).status();
        return status == 204 || status == 200;
    }

    @Override
    public String refund(String transactionId, String outRefundNo, BigDecimal refundAmount, BigDecimal totalAmount, String reason)
    {
        WxPayService.Resp resp = wxPayService.refund(transactionId, outRefundNo, refundAmount, totalAmount, reason);
        String status = resp.body().getString("status");
        if (resp.status() != 200 || status == null) return "FAILED:" + resp.body().getString("code");
        return status;
    }

    @Override
    public String queryRefund(String outRefundNo)
    {
        WxPayService.Resp resp = wxPayService.queryRefund(outRefundNo);
        if (resp.status() != 200) return null;
        return resp.body().getString("status");
    }

    @Override
    public Map<String, Object> verifyNotify(String timestamp, String nonce, String signature, String serial, String rawBody)
    {
        return wxPayService.verifyAndDecrypt(timestamp, nonce, signature, serial, rawBody);
    }
}
