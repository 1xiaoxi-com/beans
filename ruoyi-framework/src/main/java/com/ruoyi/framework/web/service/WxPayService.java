package com.ruoyi.framework.web.service;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;

/**
 * 微信支付 API v3（小程序 JSAPI 支付）：下单、查单、关单、退款、回调验签与解密。
 * 只用 JDK 自带的 RSA / AES-GCM / HttpClient，不依赖第三方 SDK。
 * 配置在 config/local.yml 的 wechat.pay.*；日志不记录密钥、签名和请求体。
 */
@Component
public class WxPayService
{
    private static final Logger log = LoggerFactory.getLogger(WxPayService.class);

    private static final String API_BASE = "https://api.mch.weixin.qq.com";

    public static final String NOTIFY_PAY_PATH = "/app/pay/notify";

    public static final String NOTIFY_REFUND_PATH = "/app/pay/refund-notify";

    @Value("${wechat.miniapp.appid:}")
    private String appid;

    @Value("${wechat.pay.mchid:}")
    private String mchid;

    @Value("${wechat.pay.serial-no:}")
    private String serialNo;

    @Value("${wechat.pay.private-key-path:}")
    private String privateKeyPath;

    @Value("${wechat.pay.api-v3-key:}")
    private String apiV3Key;

    @Value("${wechat.pay.public-key-id:}")
    private String publicKeyId;

    @Value("${wechat.pay.public-key-path:}")
    private String publicKeyPath;

    @Value("${wechat.pay.notify-domain:}")
    private String notifyDomain;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    private volatile PrivateKey privateKey;

    private volatile PublicKey publicKey;

    /** 支付接口返回结果：状态码和 JSON 正文（204 时正文为空对象） */
    public record Resp(int status, JSONObject body) {}

    /** 配置齐全且私钥文件可读时才启用；未启用时充值页保持「暂未开放」 */
    public boolean isEnabled()
    {
        return notBlank(appid) && notBlank(mchid) && notBlank(serialNo) && notBlank(notifyDomain)
                && notBlank(apiV3Key) && apiV3Key.length() == 32 && notBlank(privateKeyPath) && Files.isReadable(Path.of(privateKeyPath));
    }

    /**
     * JSAPI 下单，返回小程序 wx.requestPayment 需要的参数：timeStamp、nonceStr、package、signType、paySign。
     */
    public Map<String, String> prepay(String openid, String outTradeNo, String description, BigDecimal amount, int expireMinutes)
    {
        requireEnabled();
        JSONObject body = new JSONObject();
        body.put("appid", appid);
        body.put("mchid", mchid);
        body.put("description", description);
        body.put("out_trade_no", outTradeNo);
        body.put("time_expire", OffsetDateTime.now(ZoneOffset.ofHours(8)).plusMinutes(expireMinutes).truncatedTo(ChronoUnit.SECONDS).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        body.put("notify_url", notifyDomain + NOTIFY_PAY_PATH);
        body.put("amount", new JSONObject(Map.of("total", fen(amount), "currency", "CNY")));
        body.put("payer", new JSONObject(Map.of("openid", openid)));
        Resp resp = call("POST", "/v3/pay/transactions/jsapi", body.toJSONString());
        String prepayId = resp.body().getString("prepay_id");
        if (resp.status() != 200 || prepayId == null)
        {
            log.error("微信支付下单失败 status={} code={} message={}", resp.status(), resp.body().getString("code"), resp.body().getString("message"));
            throw new ServiceException("微信支付下单失败，请稍后再试");
        }
        String timeStamp = String.valueOf(System.currentTimeMillis() / 1000);
        String nonceStr = nonce();
        String pkg = "prepay_id=" + prepayId;
        Map<String, String> params = new HashMap<>();
        params.put("timeStamp", timeStamp);
        params.put("nonceStr", nonceStr);
        params.put("package", pkg);
        params.put("signType", "RSA");
        params.put("paySign", sign(appid + "\n" + timeStamp + "\n" + nonceStr + "\n" + pkg + "\n"));
        return params;
    }

    /** 按商户订单号查询，用于支付回调丢失时主动补单 */
    public Resp queryByOutTradeNo(String outTradeNo)
    {
        requireEnabled();
        return call("GET", "/v3/pay/transactions/out-trade-no/" + outTradeNo + "?mchid=" + mchid, "");
    }

    /** 关闭未支付订单（会员重新下单或订单超时） */
    public Resp close(String outTradeNo)
    {
        requireEnabled();
        return call("POST", "/v3/pay/transactions/out-trade-no/" + outTradeNo + "/close", new JSONObject(Map.of("mchid", mchid)).toJSONString());
    }

    /**
     * 申请退款（提现原路退回）。同一个 outRefundNo 重复申请，微信返回原退款单，不会重复退。
     */
    public Resp refund(String transactionId, String outRefundNo, BigDecimal refundAmount, BigDecimal totalAmount, String reason)
    {
        requireEnabled();
        JSONObject body = new JSONObject();
        body.put("transaction_id", transactionId);
        body.put("out_refund_no", outRefundNo);
        body.put("reason", reason);
        body.put("notify_url", notifyDomain + NOTIFY_REFUND_PATH);
        body.put("amount", new JSONObject(Map.of("refund", fen(refundAmount), "total", fen(totalAmount), "currency", "CNY")));
        return call("POST", "/v3/refund/domestic/refunds", body.toJSONString());
    }

    /** 查询退款单，回调丢失时补单 */
    public Resp queryRefund(String outRefundNo)
    {
        requireEnabled();
        return call("GET", "/v3/refund/domestic/refunds/" + outRefundNo, "");
    }

    /**
     * 校验回调签名并解密资源，返回明文 JSON。签名不对、公钥 ID 不符或解密失败都抛出异常，调用方返回 FAIL 让微信重试。
     */
    public JSONObject verifyAndDecrypt(String timestamp, String nonce, String signature, String serial, String rawBody)
    {
        requireEnabled();
        if (!notBlank(timestamp) || !notBlank(nonce) || !notBlank(signature) || !notBlank(rawBody)) throw new ServiceException("回调参数缺失");
        // 5 分钟内的回调才接受，防止重放
        try
        {
            if (Math.abs(System.currentTimeMillis() / 1000 - Long.parseLong(timestamp)) > 300) throw new ServiceException("回调时间戳过期");
        }
        catch (NumberFormatException e)
        {
            throw new ServiceException("回调时间戳无效");
        }
        if (notBlank(publicKeyId) && serial != null && !serial.equals(publicKeyId)) throw new ServiceException("回调公钥 ID 不匹配");
        try
        {
            Signature verifier = Signature.getInstance("SHA256withRSA");
            verifier.initVerify(loadPublicKey());
            verifier.update((timestamp + "\n" + nonce + "\n" + rawBody + "\n").getBytes(StandardCharsets.UTF_8));
            if (!verifier.verify(Base64.getDecoder().decode(signature))) throw new ServiceException("回调签名校验失败");
            JSONObject resource = JSONObject.parseObject(rawBody).getJSONObject("resource");
            return JSONObject.parseObject(decrypt(resource.getString("associated_data"), resource.getString("nonce"), resource.getString("ciphertext")));
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            log.error("微信支付回调验签或解密异常: {}", e.getClass().getSimpleName());
            throw new ServiceException("回调验签失败");
        }
    }

    private String decrypt(String associatedData, String nonce, String ciphertext) throws Exception
    {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(apiV3Key.getBytes(StandardCharsets.UTF_8), "AES"), new GCMParameterSpec(128, nonce.getBytes(StandardCharsets.UTF_8)));
        if (associatedData != null) cipher.updateAAD(associatedData.getBytes(StandardCharsets.UTF_8));
        return new String(cipher.doFinal(Base64.getDecoder().decode(ciphertext)), StandardCharsets.UTF_8);
    }

    private Resp call(String method, String path, String body)
    {
        String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
        String nonce = nonce();
        String signature = sign(method + "\n" + path + "\n" + timestamp + "\n" + nonce + "\n" + body + "\n");
        String auth = "WECHATPAY2-SHA256-RSA2048 mchid=\"" + mchid + "\",nonce_str=\"" + nonce + "\",signature=\"" + signature + "\",timestamp=\"" + timestamp + "\",serial_no=\"" + serialNo + "\"";
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(API_BASE + path))
                .header("Authorization", auth).header("Accept", "application/json").header("Content-Type", "application/json")
                .header("User-Agent", "beans-craft/1.0").timeout(Duration.ofSeconds(10));
        builder = "GET".equals(method) ? builder.GET() : builder.method(method, HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        try
        {
            HttpResponse<String> response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            String text = response.body();
            JSONObject json = text == null || text.isBlank() ? new JSONObject() : JSONObject.parseObject(text);
            return new Resp(response.statusCode(), json == null ? new JSONObject() : json);
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
            throw new ServiceException("微信支付请求中断，请稍后再试");
        }
        catch (Exception e)
        {
            log.error("请求微信支付异常: {}", e.getClass().getSimpleName());
            throw new ServiceException("微信支付连接失败，请稍后再试");
        }
    }

    private String sign(String message)
    {
        try
        {
            Signature signer = Signature.getInstance("SHA256withRSA");
            signer.initSign(loadPrivateKey());
            signer.update(message.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(signer.sign());
        }
        catch (Exception e)
        {
            log.error("微信支付签名失败: {}", e.getClass().getSimpleName());
            throw new ServiceException("微信支付签名失败，请检查商户私钥配置");
        }
    }

    private PrivateKey loadPrivateKey() throws Exception
    {
        if (privateKey == null)
        {
            byte[] der = Base64.getMimeDecoder().decode(pem(privateKeyPath));
            privateKey = KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(der));
        }
        return privateKey;
    }

    private PublicKey loadPublicKey() throws Exception
    {
        if (publicKey == null)
        {
            if (!notBlank(publicKeyPath) || !Files.isReadable(Path.of(publicKeyPath))) throw new ServiceException("未配置微信支付公钥文件");
            byte[] der = Base64.getMimeDecoder().decode(pem(publicKeyPath));
            publicKey = KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(der));
        }
        return publicKey;
    }

    /** 读取 PEM 文件，去掉头尾行 */
    private static String pem(String path) throws Exception
    {
        return Files.readString(Path.of(path)).replaceAll("-----[A-Z ]+-----", "").replaceAll("\\s", "");
    }

    private void requireEnabled()
    {
        if (!isEnabled()) throw new ServiceException("微信支付暂未开通");
    }

    private static long fen(BigDecimal yuan)
    {
        return yuan.movePointRight(2).setScale(0, java.math.RoundingMode.UNNECESSARY).longValueExact();
    }

    private static String nonce() { return UUID.randomUUID().toString().replace("-", ""); }

    private static boolean notBlank(String value) { return value != null && !value.isBlank(); }
}
