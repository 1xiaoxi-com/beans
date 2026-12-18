package com.ruoyi.framework.web.service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import jakarta.annotation.PostConstruct;

/**
 * 微信小程序服务端接口：登录凭证校验、接口调用凭据、手机号快速验证。
 * 请求地址中带有 AppSecret 和 access_token，日志只记录错误码，不记录 URL 和凭证。
 */
@Component
public class WxMiniAppService
{
    private static final Logger log = LoggerFactory.getLogger(WxMiniAppService.class);

    private static final String API_BASE = "https://api.weixin.qq.com";

    private static final String ACCESS_TOKEN_KEY = "wx_miniapp_access_token:";

    /** access_token 失效或过期 */
    private static final int ERR_TOKEN_INVALID = 40001;
    private static final int ERR_TOKEN_EXPIRED = 42001;

    /** 内容安全检测命中风险 */
    private static final int ERR_RISKY_CONTENT = 87014;

    @Value("${wechat.miniapp.appid:}")
    private String appid;

    @Value("${wechat.miniapp.secret:}")
    private String secret;

    @Autowired
    private RedisCache redisCache;

    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    /** 登录会话信息。session_key 不对外返回也不落库。 */
    public record Session(String openid, String unionid) {}

    /** 手机号信息，phone 不含区号。 */
    public record Phone(String phone, String countryCode) {}

    /** 启动时检查配置，缺少 AppSecret 时提前在日志里提示，避免等到用户登录才发现。 */
    @PostConstruct
    public void checkConfig()
    {
        if (StringUtils.isEmpty(appid) || StringUtils.isEmpty(secret))
        {
            log.error("小程序 AppID 或 AppSecret 未配置，小程序将无法登录。请在 config/local.yml 填写 wechat.miniapp.secret，或设置环境变量 WECHAT_MINIAPP_SECRET");
        }
        else
        {
            log.info("小程序登录已启用 appid={}", appid);
        }
    }

    /**
     * 小程序登录：用 wx.login 获取的 code 换取 openid。
     */
    public Session code2Session(String code)
    {
        requireConfigured();
        if (StringUtils.isEmpty(code)) throw new ServiceException("登录凭证不能为空");
        String query = "appid=" + encode(appid) + "&secret=" + encode(secret) + "&js_code=" + encode(code) + "&grant_type=authorization_code";
        JSONObject body = get("/sns/jscode2session?" + query);
        int errcode = body.getIntValue("errcode");
        if (errcode != 0 || StringUtils.isEmpty(body.getString("openid")))
        {
            log.error("微信登录失败 errcode={} errmsg={}", errcode, body.getString("errmsg"));
            throw new ServiceException(switch (errcode)
            {
                case 40029, 40163 -> "登录凭证已失效，请重试";
                case 45011 -> "登录过于频繁，请稍后再试";
                case 40226 -> "当前微信账号存在风险，暂时无法登录";
                default -> "微信登录失败，请稍后再试";
            });
        }
        return new Session(body.getString("openid"), body.getString("unionid"));
    }

    /**
     * 手机号快速验证：用 getPhoneNumber 按钮返回的 code 换取用户手机号。
     */
    public Phone getPhoneNumber(String code)
    {
        requireConfigured();
        if (StringUtils.isEmpty(code)) throw new ServiceException("手机号授权凭证不能为空");
        String payload = JSON.toJSONString(Map.of("code", code));
        JSONObject body = post("/wxa/business/getuserphonenumber?access_token=" + encode(getAccessToken(false)), payload);
        int errcode = body.getIntValue("errcode");
        if (errcode == ERR_TOKEN_INVALID || errcode == ERR_TOKEN_EXPIRED)
        {
            body = post("/wxa/business/getuserphonenumber?access_token=" + encode(getAccessToken(true)), payload);
            errcode = body.getIntValue("errcode");
        }
        JSONObject info = body.getJSONObject("phone_info");
        if (errcode != 0 || info == null)
        {
            log.error("获取手机号失败 errcode={} errmsg={}", errcode, body.getString("errmsg"));
            throw new ServiceException(errcode == 40029 ? "手机号授权已失效，请重新授权" : "获取手机号失败，请稍后再试");
        }
        return new Phone(info.getString("purePhoneNumber"), info.getString("countryCode"));
    }

    /**
     * 生成不限数量的小程序码（getwxacodeunlimit），返回 PNG 图片字节。
     * 小程序必须已发布线上版本，否则 page 参数校验不通过（errcode 41030）。
     *
     * @param scene 最多 32 个可见字符，小程序在启动参数 query.scene 中读取
     * @param page  已发布的页面路径，不带开头的 /
     */
    public byte[] getUnlimitedQrCode(String scene, String page)
    {
        requireConfigured();
        Map<String, Object> params = new HashMap<>();
        params.put("scene", scene);
        params.put("page", page);
        params.put("check_path", true);
        params.put("env_version", "release");
        params.put("width", 430);
        String payload = JSON.toJSONString(params);
        HttpResponse<byte[]> response = postBytes("/wxa/getwxacodeunlimit?access_token=" + encode(getAccessToken(false)), payload);
        JSONObject error = jsonError(response);
        if (error != null && (error.getIntValue("errcode") == ERR_TOKEN_INVALID || error.getIntValue("errcode") == ERR_TOKEN_EXPIRED))
        {
            response = postBytes("/wxa/getwxacodeunlimit?access_token=" + encode(getAccessToken(true)), payload);
            error = jsonError(response);
        }
        if (error != null)
        {
            int errcode = error.getIntValue("errcode");
            log.error("生成小程序码失败 errcode={} errmsg={}", errcode, error.getString("errmsg"));
            throw new ServiceException(errcode == 41030 ? "小程序尚未发布线上版本，暂时无法生成小程序码" : "生成小程序码失败，请稍后再试");
        }
        return response.body();
    }

    /**
     * 文本内容安全检测（msgSecCheck 2.0）。返回 suggest：pass / review / risky；接口异常时返回 null。
     * 用户需要在近两小时内访问过小程序，openid 才有效。
     */
    public JSONObject msgSecCheck(String openid, String content)
    {
        try
        {
            requireConfigured();
            String payload = JSON.toJSONString(Map.of("content", content, "version", 2, "scene", 3, "openid", openid));
            JSONObject body = post("/wxa/msg_sec_check?access_token=" + encode(getAccessToken(false)), payload);
            int errcode = body.getIntValue("errcode");
            if (errcode == ERR_TOKEN_INVALID || errcode == ERR_TOKEN_EXPIRED)
            {
                body = post("/wxa/msg_sec_check?access_token=" + encode(getAccessToken(true)), payload);
                errcode = body.getIntValue("errcode");
            }
            if (errcode != 0)
            {
                log.error("内容安全检测失败 errcode={} errmsg={}", errcode, body.getString("errmsg"));
                return null;
            }
            return body.getJSONObject("result");
        }
        catch (ServiceException e)
        {
            return null;
        }
    }

    /**
     * 图片内容安全检测（imgSecCheck，同步）。图片要先转成不超过 1MB 的 JPEG。
     * 返回 true 通过、false 命中风险（errcode 87014）；接口异常时返回 null。
     */
    public Boolean imgSecCheck(byte[] jpeg)
    {
        try
        {
            requireConfigured();
            JSONObject body = postImage("/wxa/img_sec_check?access_token=" + encode(getAccessToken(false)), jpeg);
            int errcode = body.getIntValue("errcode");
            if (errcode == ERR_TOKEN_INVALID || errcode == ERR_TOKEN_EXPIRED)
            {
                body = postImage("/wxa/img_sec_check?access_token=" + encode(getAccessToken(true)), jpeg);
                errcode = body.getIntValue("errcode");
            }
            if (errcode == 0) return Boolean.TRUE;
            if (errcode == ERR_RISKY_CONTENT) return Boolean.FALSE;
            log.error("图片内容安全检测失败 errcode={} errmsg={}", errcode, body.getString("errmsg"));
            return null;
        }
        catch (ServiceException e)
        {
            return null;
        }
    }

    /**
     * 发送订阅消息（PRD 7.12）。会员未授权、额度用完或模板不存在时返回错误说明，由调用方记录后放弃。
     *
     * @param data 模板字段与取值，如 {"thing1": {"value": "..."}}
     */
    public String sendSubscribeMessage(String openid, String templateId, String page, JSONObject data)
    {
        requireConfigured();
        Map<String, Object> payload = new HashMap<>();
        payload.put("touser", openid);
        payload.put("template_id", templateId);
        if (StringUtils.isNotEmpty(page)) payload.put("page", page);
        payload.put("data", data);
        payload.put("miniprogram_state", "formal");
        payload.put("lang", "zh_CN");
        String body = JSON.toJSONString(payload);
        JSONObject result = post("/cgi-bin/message/subscribe/send?access_token=" + encode(getAccessToken(false)), body);
        int errcode = result.getIntValue("errcode");
        if (errcode == ERR_TOKEN_INVALID || errcode == ERR_TOKEN_EXPIRED)
        {
            result = post("/cgi-bin/message/subscribe/send?access_token=" + encode(getAccessToken(true)), body);
            errcode = result.getIntValue("errcode");
        }
        if (errcode != 0) return "errcode " + errcode + " " + result.getString("errmsg");
        return null;
    }

    /** 以 multipart/form-data 上传一张图片（字段名 media），返回微信的 JSON 响应 */
    private JSONObject postImage(String path, byte[] jpeg)
    {
        String boundary = "----craft" + Long.toHexString(System.nanoTime());
        byte[] head = ("--" + boundary + "\r\nContent-Disposition: form-data; name=\"media\"; filename=\"image.jpg\"\r\nContent-Type: image/jpeg\r\n\r\n").getBytes(StandardCharsets.UTF_8);
        byte[] tail = ("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8);
        byte[] payload = new byte[head.length + jpeg.length + tail.length];
        System.arraycopy(head, 0, payload, 0, head.length);
        System.arraycopy(jpeg, 0, payload, head.length, jpeg.length);
        System.arraycopy(tail, 0, payload, head.length + jpeg.length, tail.length);
        return send(HttpRequest.newBuilder(URI.create(API_BASE + path))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(payload)));
    }

    /** 成功时微信直接返回图片；失败时返回 JSON 错误 */
    private JSONObject jsonError(HttpResponse<byte[]> response)
    {
        String type = response.headers().firstValue("Content-Type").orElse("");
        if (type.startsWith("image/")) return null;
        JSONObject body = JSON.parseObject(new String(response.body(), StandardCharsets.UTF_8));
        return body == null ? new JSONObject() : body;
    }

    private HttpResponse<byte[]> postBytes(String path, String json)
    {
        try
        {
            HttpRequest request = HttpRequest.newBuilder(URI.create(API_BASE + path))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                    .timeout(Duration.ofSeconds(10)).build();
            return httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
            throw new ServiceException("微信服务请求中断，请稍后再试");
        }
        catch (Exception e)
        {
            log.error("请求微信服务异常: {}", e.getClass().getSimpleName());
            throw new ServiceException("微信服务连接失败，请稍后再试");
        }
    }

    /**
     * 获取稳定版接口调用凭据并缓存，多实例部署时不会互相顶掉。
     */
    private String getAccessToken(boolean forceRefresh)
    {
        String cacheKey = ACCESS_TOKEN_KEY + appid;
        if (!forceRefresh)
        {
            String cached = redisCache.getCacheObject(cacheKey);
            if (StringUtils.isNotEmpty(cached)) return cached;
        }
        String payload = JSON.toJSONString(Map.of("grant_type", "client_credential", "appid", appid, "secret", secret, "force_refresh", forceRefresh));
        JSONObject body = post("/cgi-bin/stable_token", payload);
        String token = body.getString("access_token");
        if (StringUtils.isEmpty(token))
        {
            log.error("获取微信接口凭据失败 errcode={} errmsg={}", body.getIntValue("errcode"), body.getString("errmsg"));
            throw new ServiceException("微信服务暂不可用，请稍后再试");
        }
        // 提前 5 分钟过期，避免临界时刻使用旧凭据
        int ttl = Math.max(body.getIntValue("expires_in", 7200) - 300, 60);
        redisCache.setCacheObject(cacheKey, token, ttl, TimeUnit.SECONDS);
        return token;
    }

    private JSONObject get(String path)
    {
        return send(HttpRequest.newBuilder(URI.create(API_BASE + path)).GET());
    }

    private JSONObject post(String path, String json)
    {
        return send(HttpRequest.newBuilder(URI.create(API_BASE + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8)));
    }

    private JSONObject send(HttpRequest.Builder builder)
    {
        try
        {
            HttpResponse<String> response = httpClient.send(builder.timeout(Duration.ofSeconds(10)).build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            JSONObject body = JSON.parseObject(response.body());
            if (body == null) throw new ServiceException("微信服务响应异常，请稍后再试");
            return body;
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
            throw new ServiceException("微信服务请求中断，请稍后再试");
        }
        catch (Exception e)
        {
            log.error("请求微信服务异常: {}", e.getClass().getSimpleName());
            throw new ServiceException("微信服务连接失败，请稍后再试");
        }
    }

    private void requireConfigured()
    {
        if (StringUtils.isEmpty(appid) || StringUtils.isEmpty(secret))
        {
            throw new ServiceException("小程序 AppID 或 AppSecret 未配置");
        }
    }

    private static String encode(String value)
    {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
