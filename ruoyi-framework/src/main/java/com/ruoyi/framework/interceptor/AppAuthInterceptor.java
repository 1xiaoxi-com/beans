package com.ruoyi.framework.interceptor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.annotation.AppPublic;
import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.ServletUtils;
import com.ruoyi.framework.security.context.AppMemberContextHolder;
import com.ruoyi.framework.web.service.AppTokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 小程序接口鉴权：/app/** 默认要求登录，标注 @AppPublic 的接口允许游客访问。
 */
@Component
public class AppAuthInterceptor implements HandlerInterceptor
{
    @Autowired
    private AppTokenService appTokenService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
    {
        if (!(handler instanceof HandlerMethod handlerMethod)) return true;
        Long memberId = appTokenService.getMemberId(request);
        if (memberId != null)
        {
            AppMemberContextHolder.setMemberId(memberId);
            return true;
        }
        boolean isPublic = AnnotationUtils.findAnnotation(handlerMethod.getMethod(), AppPublic.class) != null
                || AnnotationUtils.findAnnotation(handlerMethod.getBeanType(), AppPublic.class) != null;
        if (isPublic) return true;
        ServletUtils.renderString(response, JSON.toJSONString(AjaxResult.error(HttpStatus.UNAUTHORIZED, "登录已过期，请重新登录")));
        return false;
    }
}
