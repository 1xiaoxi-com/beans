package com.ruoyi.web.controller.app;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.AppPublic;
import com.ruoyi.system.service.ICraftPayGateway;
import com.ruoyi.system.service.ICraftRechargeService;
import com.ruoyi.system.service.ICraftWithdrawService;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 微信支付回调：由微信服务器调用，不带会员令牌，所以整个控制器免登录，安全性靠验签。
 * 路径与 WxPayService.NOTIFY_PAY_PATH 保持一致（/app/pay/notify），下单时就是把这个地址发给微信。
 * 响应必须是微信要求的原始 JSON，成功返回 200 + SUCCESS，失败返回非 2xx 让微信稍后重试。
 */
@AppPublic
@RestController
@RequestMapping("/app/pay")
public class AppPayController
{
    private static final Logger log = LoggerFactory.getLogger(AppPayController.class);

    @Autowired
    private ICraftRechargeService rechargeService;

    @Autowired
    private ICraftWithdrawService withdrawService;

    @Autowired
    private ICraftPayGateway payGateway;

    @PostMapping("/notify")
    public ResponseEntity<Map<String, String>> payNotify(HttpServletRequest request)
    {
        try
        {
            String rawBody = new String(request.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, Object> resource = payGateway.verifyNotify(request.getHeader("Wechatpay-Timestamp"), request.getHeader("Wechatpay-Nonce"),
                    request.getHeader("Wechatpay-Signature"), request.getHeader("Wechatpay-Serial"), rawBody);
            rechargeService.handlePayNotify(resource);
            return ResponseEntity.ok(result("SUCCESS", "成功"));
        }
        catch (Exception e)
        {
            // 验签失败、金额不符、入账异常都不应返回成功；微信会按退避策略重发
            log.warn("微信支付回调处理失败: {}", e.getMessage());
            return ResponseEntity.status(500).body(result("FAIL", "处理失败"));
        }
    }

    /** 退款结果回调，路径与 WxPayService.NOTIFY_REFUND_PATH 一致（/app/pay/refund-notify），验签与响应规则同支付回调 */
    @PostMapping("/refund-notify")
    public ResponseEntity<Map<String, String>> refundNotify(HttpServletRequest request)
    {
        try
        {
            String rawBody = new String(request.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, Object> resource = payGateway.verifyNotify(request.getHeader("Wechatpay-Timestamp"), request.getHeader("Wechatpay-Nonce"),
                    request.getHeader("Wechatpay-Signature"), request.getHeader("Wechatpay-Serial"), rawBody);
            withdrawService.handleRefundNotify(resource);
            return ResponseEntity.ok(result("SUCCESS", "成功"));
        }
        catch (Exception e)
        {
            log.warn("微信退款回调处理失败: {}", e.getMessage());
            return ResponseEntity.status(500).body(result("FAIL", "处理失败"));
        }
    }

    private Map<String, String> result(String code, String message)
    {
        Map<String, String> result = new HashMap<>();
        result.put("code", code);
        result.put("message", message);
        return result;
    }
}
