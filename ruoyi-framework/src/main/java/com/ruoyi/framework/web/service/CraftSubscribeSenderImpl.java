package com.ruoyi.framework.web.service;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.system.service.ICraftRuleService;
import com.ruoyi.system.service.ICraftSubscribeSender;

/**
 * 微信订阅消息发送。模板 ID 与字段映射在后台「业务规则 → 订阅消息」配置，留空表示不发送。
 */
@Service
public class CraftSubscribeSenderImpl implements ICraftSubscribeSender
{
    private static final Logger log = LoggerFactory.getLogger(CraftSubscribeSenderImpl.class);

    @Autowired
    private WxMiniAppService wxMiniAppService;

    @Autowired
    private ICraftRuleService ruleService;

    /** 微信模板字段长度限制：thing 20、phrase 5、name 10、character_string 32 */
    private static final Map<String, Integer> LIMITS = Map.of(
            "thing", 20, "phrase", 5, "name", 10, "character_string", 32);

    @Override
    public void send(String openid, String scene, String page, Map<String, String> values)
    {
        String config = ruleService.getOptional("craft.subscribe." + scene);
        if (config == null || config.isEmpty()) return;
        JSONObject json = JSON.parseObject(config);
        if (json == null) return;
        String templateId = json.getString("templateId");
        JSONObject mapping = json.getJSONObject("data");
        if (templateId == null || templateId.isEmpty() || mapping == null || mapping.isEmpty()) return;
        JSONObject data = new JSONObject();
        for (String field : mapping.keySet())
        {
            String key = mapping.getString(field);
            String value = values == null ? null : values.get(key);
            if (value == null) value = "";
            data.put(field, Map.of("value", fit(field, value)));
        }
        // 微信 subscribeMessage.send 的 page 参数不能以 / 开头
        String targetPage = page != null && page.startsWith("/") ? page.substring(1) : page;
        String error = wxMiniAppService.sendSubscribeMessage(openid, templateId, targetPage, data);
        // 43101 会员未授权或额度用完，属于正常情况，只记日志不重试
        if (error != null) log.info("订阅消息未发送 scene={} {}", scene, error);
    }

    private static String fit(String field, String value)
    {
        int limit = LIMITS.entrySet().stream().filter(e -> field.startsWith(e.getKey())).map(Map.Entry::getValue).findFirst().orElse(32);
        return value.length() > limit ? value.substring(0, limit) : value;
    }
}
