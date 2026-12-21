package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.SysConfig;
import com.ruoyi.system.mapper.SysConfigMapper;
import com.ruoyi.system.service.ICraftRuleService;
import com.ruoyi.system.service.ISysConfigService;

@Service
public class CraftRuleServiceImpl implements ICraftRuleService
{
    /** 规则项：键 → 分组、类型、取值范围。新增规则时同步在 SQL 脚本中插入默认值。 */
    private record Rule(String key, String group, String type, int min, int max) {}

    private static final Map<String, Rule> RULES = new LinkedHashMap<>();

    static
    {
        add(new Rule("craft.store.name", "门店信息", "text", 1, 50));
        add(new Rule("craft.store.address", "门店信息", "text", 1, 100));
        add(new Rule("craft.store.phone", "门店信息", "text", 1, 20));
        add(new Rule("craft.store.hours", "门店信息", "text", 1, 50));
        add(new Rule("craft.store.latitude", "门店信息", "decimal", -90, 90));
        add(new Rule("craft.store.longitude", "门店信息", "decimal", -180, 180));
        add(new Rule("craft.store.serviceQr", "门店信息", "image", 0, 255));
        add(new Rule("craft.settle.minMinutes", "套餐匹配", "int", 0, 120));
        add(new Rule("craft.settle.graceMinutes", "套餐匹配", "int", 0, 120));
        add(new Rule("craft.invite.firstReward", "邀请返利", "money", 0, 1000));
        add(new Rule("craft.invite.newcomerPoints", "邀请返利", "int", 0, 100000));
        add(new Rule("craft.invite.rate.STORED", "邀请返利", "rate", 0, 100));
        add(new Rule("craft.invite.rate.MEITUAN", "邀请返利", "rate", 0, 100));
        add(new Rule("craft.invite.rate.DOUYIN", "邀请返利", "rate", 0, 100));
        add(new Rule("craft.invite.rate.ONSITE", "邀请返利", "rate", 0, 100));
        add(new Rule("craft.invite.maxTimes", "邀请返利", "int", 0, 100000));
        add(new Rule("craft.invite.maxDays", "邀请返利", "int", 0, 36500));
        add(new Rule("craft.invite.risk.windowMinutes", "疑似刷单", "int", 1, 10080));
        add(new Rule("craft.invite.risk.maxInvites", "疑似刷单", "int", 1, 1000));
        add(new Rule("craft.invite.risk.quickSettleMinutes", "疑似刷单", "int", 0, 1440));
        add(new Rule("craft.withdraw.refundDays", "储值提现", "int", 1, 365));
        add(new Rule("craft.bounty.minReward", "拼豆悬赏", "int", 1, 100000));
        add(new Rule("craft.bounty.serviceRate", "拼豆悬赏", "rate", 0, 50));
        add(new Rule("craft.bounty.maxPublishing", "拼豆悬赏", "int", 1, 100));
        add(new Rule("craft.bounty.maxTaking", "拼豆悬赏", "int", 1, 100));
        add(new Rule("craft.bounty.autoConfirmDays", "拼豆悬赏", "int", 1, 60));
        add(new Rule("craft.bounty.overdueReclaimHours", "拼豆悬赏", "int", 1, 720));
        add(new Rule("craft.bounty.takerExpRate", "拼豆悬赏", "rate", 0, 10));
        add(new Rule("craft.bounty.publisherExpRate", "拼豆悬赏", "rate", 0, 10));
        add(new Rule("craft.credit.defaultPenalty", "信用分", "int", 0, 100));
        add(new Rule("craft.credit.threshold", "信用分", "int", 0, 100));
        add(new Rule("craft.credit.banDays", "信用分", "int", 1, 365));
        add(new Rule("craft.rank.reward1", "榜单奖励", "int", 0, 100000));
        add(new Rule("craft.rank.reward2", "榜单奖励", "int", 0, 100000));
        add(new Rule("craft.rank.reward3", "榜单奖励", "int", 0, 100000));
        add(new Rule("craft.rank.autoGrant", "榜单奖励", "int", 0, 1));
        add(new Rule("craft.booking.slots", "到店预约", "text", 11, 500));
        add(new Rule("craft.booking.days", "到店预约", "int", 1, 60));
        add(new Rule("craft.booking.maxActive", "到店预约", "int", 1, 20));
        add(new Rule("craft.booking.maxPeople", "到店预约", "int", 1, 20));
        add(new Rule("craft.booking.nailMaxPerSlot", "到店预约", "int", 1, 50));
        add(new Rule("craft.exchange.expireDays", "积分兑换", "int", 1, 365));
        add(new Rule("craft.exchange.remindDays", "积分兑换", "int", 0, 30));
        for (String scene : List.of("SETTLE", "RECHARGE", "WITHDRAW", "BOUNTY_TAKEN", "BOUNTY_ACCEPTING", "BOUNTY_DONE", "BOUNTY_OVERDUE", "EXCHANGE_EXPIRE"))
        {
            add(new Rule("craft.subscribe." + scene, "订阅消息", "subscribe", 0, 1000));
        }
    }

    private static void add(Rule rule) { RULES.put(rule.key(), rule); }

    @Autowired
    private ISysConfigService configService;

    @Autowired
    private SysConfigMapper configMapper;

    @Override
    public List<Map<String, Object>> listRules()
    {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Rule rule : RULES.values())
        {
            SysConfig config = configMapper.checkConfigKeyUnique(rule.key());
            Map<String, Object> item = new HashMap<>();
            item.put("key", rule.key());
            item.put("group", rule.group());
            item.put("type", rule.type());
            item.put("min", rule.min());
            item.put("max", rule.max());
            item.put("name", config == null ? rule.key() : config.getConfigName());
            item.put("remark", config == null ? "" : config.getRemark());
            item.put("value", config == null ? "" : config.getConfigValue());
            list.add(item);
        }
        return list;
    }

    @Override
    @Transactional
    public void updateRules(Map<String, String> values, String username)
    {
        if (values == null || values.isEmpty()) throw new ServiceException("没有需要保存的规则");
        for (Map.Entry<String, String> entry : values.entrySet())
        {
            Rule rule = RULES.get(entry.getKey());
            if (rule == null) throw new ServiceException("未知的规则项：" + entry.getKey());
            SysConfig config = configMapper.checkConfigKeyUnique(rule.key());
            if (config == null) throw new ServiceException("规则项未初始化，请先执行数据库脚本：" + rule.key());
            String value = validate(rule, config.getConfigName(), entry.getValue());
            if (value.equals(config.getConfigValue())) continue;
            config.setConfigValue(value);
            config.setUpdateBy(username);
            configService.updateConfig(config);
        }
    }

    @Override
    public int getInt(String key)
    {
        try
        {
            return Integer.parseInt(getString(key).trim());
        }
        catch (NumberFormatException e)
        {
            throw new ServiceException("业务规则配置有误：" + key);
        }
    }

    @Override
    public BigDecimal getDecimal(String key)
    {
        try
        {
            return new BigDecimal(getString(key).trim());
        }
        catch (NumberFormatException e)
        {
            throw new ServiceException("业务规则配置有误：" + key);
        }
    }

    @Override
    public String getString(String key)
    {
        String value = configService.selectConfigByKey(key);
        if (value == null || value.isEmpty()) throw new ServiceException("业务规则未配置：" + key);
        return value;
    }

    @Override
    public String getOptional(String key)
    {
        String value = configService.selectConfigByKey(key);
        return value == null ? "" : value.trim();
    }

    @Override
    public Map<String, Object> storeInfo()
    {
        Map<String, Object> store = new HashMap<>();
        store.put("name", configService.selectConfigByKey("craft.store.name"));
        store.put("address", configService.selectConfigByKey("craft.store.address"));
        store.put("phone", configService.selectConfigByKey("craft.store.phone"));
        store.put("hours", configService.selectConfigByKey("craft.store.hours"));
        store.put("latitude", toDecimal(configService.selectConfigByKey("craft.store.latitude")));
        store.put("longitude", toDecimal(configService.selectConfigByKey("craft.store.longitude")));
        store.put("serviceQr", getOptional("craft.store.serviceQr"));
        return store;
    }

    private String validate(Rule rule, String label, String raw)
    {
        String value = raw == null ? "" : raw.trim();
        switch (rule.type())
        {
            case "int" -> {
                int number;
                try { number = Integer.parseInt(value); }
                catch (NumberFormatException e) { throw new ServiceException(label + " 必须是整数"); }
                if (number < rule.min() || number > rule.max()) throw new ServiceException(label + " 必须在 " + rule.min() + " 到 " + rule.max() + " 之间");
            }
            case "money", "rate" -> {
                BigDecimal number;
                try { number = new BigDecimal(value); }
                catch (NumberFormatException e) { throw new ServiceException(label + " 必须是数字"); }
                if (number.scale() > 2) throw new ServiceException(label + " 最多两位小数");
                if (number.compareTo(BigDecimal.valueOf(rule.min())) < 0 || number.compareTo(BigDecimal.valueOf(rule.max())) > 0) throw new ServiceException(label + " 必须在 " + rule.min() + " 到 " + rule.max() + " 之间");
                value = number.stripTrailingZeros().toPlainString();
            }
            case "decimal" -> {
                BigDecimal number;
                try { number = new BigDecimal(value); }
                catch (NumberFormatException e) { throw new ServiceException(label + " 必须是数字"); }
                if (number.compareTo(BigDecimal.valueOf(rule.min())) < 0 || number.compareTo(BigDecimal.valueOf(rule.max())) > 0) throw new ServiceException(label + " 超出范围");
            }
            case "subscribe" -> {
                if (value.isEmpty()) return "";
                if (value.length() > rule.max()) throw new ServiceException(label + " 长度不能超过 " + rule.max() + " 个字符");
                try
                {
                    JSONObject json = JSON.parseObject(value);
                    String templateId = json == null ? null : json.getString("templateId");
                    JSONObject data = json == null ? null : json.getJSONObject("data");
                    if (templateId == null || templateId.isBlank() || data == null || data.isEmpty())
                        throw new ServiceException(label + " 格式应为 {\"templateId\":\"模板ID\",\"data\":{\"thing1\":\"变量名\"}}");
                }
                catch (ServiceException e) { throw e; }
                catch (Exception e) { throw new ServiceException(label + " 必须是合法的 JSON，格式如 {\"templateId\":\"模板ID\",\"data\":{\"thing1\":\"变量名\"}}"); }
            }
            case "image" -> {
                if (value.length() > rule.max()) throw new ServiceException(label + " 路径不能超过 " + rule.max() + " 个字符");
            }
            default -> {
                if (value.length() < rule.min() || value.length() > rule.max()) throw new ServiceException(label + " 长度必须在 " + rule.min() + " 到 " + rule.max() + " 个字符之间");
            }
        }
        return value;
    }

    private BigDecimal toDecimal(String value)
    {
        try { return value == null ? null : new BigDecimal(value.trim()); }
        catch (NumberFormatException e) { return null; }
    }
}
