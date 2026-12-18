package com.ruoyi.framework.web.service;

import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.uuid.IdUtils;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 小程序用户令牌。与后台管理员的 JWT 完全隔离：
 * 使用独立请求头和 Redis 键，小程序令牌无法访问后台接口，后台令牌也不会被识别为小程序用户。
 * 每个用户只保留一个有效令牌，停用用户时可立即踢下线。
 */
@Component
public class AppTokenService
{
    private static final String TOKEN_KEY = "app_member_token:";

    private static final String SESSION_KEY = "app_member_session:";

    @Value("${app.token.header:App-Token}")
    private String header;

    @Value("${app.token.expireDays:30}")
    private int expireDays;

    @Autowired
    private RedisCache redisCache;

    /**
     * 为用户签发新令牌，同时作废该用户之前的令牌。
     */
    public String createToken(Long memberId)
    {
        removeByMember(memberId);
        String token = IdUtils.fastSimpleUUID();
        redisCache.setCacheObject(TOKEN_KEY + token, String.valueOf(memberId), expireDays, TimeUnit.DAYS);
        redisCache.setCacheObject(SESSION_KEY + memberId, token, expireDays, TimeUnit.DAYS);
        return token;
    }

    /**
     * 校验请求令牌，有效时返回用户ID。剩余有效期不足一半时自动续期。
     */
    public Long getMemberId(HttpServletRequest request)
    {
        String token = getToken(request);
        if (StringUtils.isEmpty(token)) return null;
        Object value = redisCache.getCacheObject(TOKEN_KEY + token);
        if (value == null) return null;
        Long memberId = Long.valueOf(value.toString());
        long remaining = redisCache.getExpire(TOKEN_KEY + token);
        if (remaining > 0 && remaining < TimeUnit.DAYS.toSeconds(expireDays) / 2)
        {
            redisCache.expire(TOKEN_KEY + token, expireDays, TimeUnit.DAYS);
            redisCache.expire(SESSION_KEY + memberId, expireDays, TimeUnit.DAYS);
        }
        return memberId;
    }

    /** 退出登录，作废当前请求携带的令牌。 */
    public void removeToken(HttpServletRequest request)
    {
        String token = getToken(request);
        if (StringUtils.isEmpty(token)) return;
        Object value = redisCache.getCacheObject(TOKEN_KEY + token);
        redisCache.deleteObject(TOKEN_KEY + token);
        if (value != null) redisCache.deleteObject(SESSION_KEY + value);
    }

    /** 作废指定用户的令牌，用于停用账号或重新登录。 */
    public void removeByMember(Long memberId)
    {
        String token = redisCache.getCacheObject(SESSION_KEY + memberId);
        if (StringUtils.isNotEmpty(token)) redisCache.deleteObject(TOKEN_KEY + token);
        redisCache.deleteObject(SESSION_KEY + memberId);
    }

    public long getExpireSeconds()
    {
        return TimeUnit.DAYS.toSeconds(expireDays);
    }

    private String getToken(HttpServletRequest request)
    {
        String token = request.getHeader(header);
        return token == null ? null : token.trim();
    }
}
