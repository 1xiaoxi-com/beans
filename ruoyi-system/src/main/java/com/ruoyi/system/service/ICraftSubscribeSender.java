package com.ruoyi.system.service;

import java.util.Map;

/**
 * 微信订阅消息发送（PRD 7.12）。实现在 framework 模块，调用微信 subscribeMessage.send。
 * 会员未授权、额度用完或模板未配置时直接放弃，不重试、不影响业务。
 */
public interface ICraftSubscribeSender
{
    /**
     * @param openid 会员 OpenID
     * @param scene  场景，对应业务规则 craft.subscribe.{scene}
     * @param page   点击消息打开的小程序页面
     * @param values 模板变量，按规则里的 data 映射填入模板字段
     */
    void send(String openid, String scene, String page, Map<String, String> values);
}
