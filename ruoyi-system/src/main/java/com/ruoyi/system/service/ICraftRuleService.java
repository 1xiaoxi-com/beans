package com.ruoyi.system.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 业务规则参数，存于若依参数表（键以 craft. 开头）。
 */
public interface ICraftRuleService
{
    /** 规则项定义与当前值，用于后台「业务规则」页 */
    List<Map<String, Object>> listRules();

    /** 批量修改规则值，逐项校验后写入 */
    void updateRules(Map<String, String> values, String username);

    int getInt(String key);

    BigDecimal getDecimal(String key);

    String getString(String key);

    /** 可选规则项，未配置或为空时返回空串 */
    String getOptional(String key);

    /** 小程序首页门店信息 */
    Map<String, Object> storeInfo();
}
