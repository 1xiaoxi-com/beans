package com.ruoyi.framework.security.context;

import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.exception.ServiceException;

/**
 * 当前请求的小程序用户，由 AppAuthInterceptor 写入。
 */
public class AppMemberContextHolder
{
    private static final String APP_MEMBER_CONTEXT_ATTRIBUTES = "APP_MEMBER_CONTEXT";

    public static void setMemberId(Long memberId)
    {
        RequestContextHolder.currentRequestAttributes().setAttribute(APP_MEMBER_CONTEXT_ATTRIBUTES, memberId,
                RequestAttributes.SCOPE_REQUEST);
    }

    /** 当前登录用户ID，未登录时返回 null。 */
    public static Long getMemberIdOrNull()
    {
        return (Long) RequestContextHolder.currentRequestAttributes().getAttribute(APP_MEMBER_CONTEXT_ATTRIBUTES,
                RequestAttributes.SCOPE_REQUEST);
    }

    /** 当前登录用户ID，未登录时抛出 401。 */
    public static Long getMemberId()
    {
        Long memberId = getMemberIdOrNull();
        if (memberId == null) throw new ServiceException("请先登录", HttpStatus.UNAUTHORIZED);
        return memberId;
    }
}
