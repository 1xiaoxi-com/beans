package com.ruoyi.system.service.impl;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.mapper.CraftStatsMapper;
import com.ruoyi.system.service.ICraftRuleService;
import com.ruoyi.system.service.ICraftStatsService;

@Service
public class CraftStatsServiceImpl implements ICraftStatsService
{
    /** 门店经营时间按东八区统计，与小程序、结算展示一致 */
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    @Autowired
    private CraftStatsMapper statsMapper;

    @Autowired
    private ICraftRuleService ruleService;


    @Override
    public Map<String, Object> channel(String start, String end)
    {
        Date[] range = range(start, end);
        List<Map<String, Object>> summary = statsMapper.channelSummary(range[0], range[1]);
        Map<String, Object> result = new HashMap<>();
        result.put("start", text(range[0]));
        result.put("end", text(range[1]));
        result.put("summary", summary);
        result.put("daily", statsMapper.channelDaily(range[0], range[1]));
        result.put("profit", statsMapper.profitSummary(range[0], range[1]));
        return result;
    }

    @Override
    public Map<String, Object> packageMatch(String start, String end)
    {
        Date[] range = range(start, end);
        Map<String, Object> result = new HashMap<>();
        result.put("start", text(range[0]));
        result.put("end", text(range[1]));
        result.put("packages", statsMapper.packageMatch(range[0], range[1]));
        result.put("reasons", statsMapper.changeReasons(range[0], range[1]));
        return result;
    }

    @Override
    public Map<String, Object> member(String start, String end)
    {
        Date[] range = range(start, end);
        Map<String, Object> result = new HashMap<>();
        result.put("start", text(range[0]));
        result.put("end", text(range[1]));
        result.put("daily", statsMapper.memberDaily(range[0], range[1]));
        result.put("sources", statsMapper.memberSources(range[0], range[1]));
        result.put("recharge", statsMapper.rechargeSummary(range[0], range[1]));
        result.put("consume", statsMapper.consumeSummary(range[0], range[1]));
        result.put("withdraw", statsMapper.withdrawSummary(range[0], range[1]));
        result.put("balanceEnd", statsMapper.balanceEnd(range[1]));
        return result;
    }

    @Override
    public Map<String, Object> points(String start, String end)
    {
        Date[] range = range(start, end);
        Map<String, Object> result = new HashMap<>();
        result.put("start", text(range[0]));
        result.put("end", text(range[1]));
        result.put("byType", statsMapper.pointsByType(range[0], range[1]));
        result.put("pointsEnd", statsMapper.pointsEnd(range[1]));
        result.put("invite", statsMapper.inviteSummary(range[0], range[1]));
        result.put("bounty", statsMapper.bountySummary(range[0], range[1]));
        return result;
    }

    @Override
    public Map<String, Object> workbench()
    {
        LocalDate today = LocalDate.now(ZONE);
        Date begin = atStart(today);
        Date end = atStart(today.plusDays(1));
        Map<String, Object> result = new HashMap<>(statsMapper.workbench(begin, end));
        result.put("date", today.toString());
        result.put("storeName", ruleService.getString("craft.store.name"));
        return result;
    }

    /**
     * 默认最近 30 天（含今天）：结束日期算到次日零点，避免当天的数据被截掉。
     * 起止日期都按门店时区换算成 Date，SQL 只用传入的时间边界。
     */
    private Date[] range(String start, String end)
    {
        LocalDate today = LocalDate.now(ZONE);
        LocalDate last = parse(end, today);
        LocalDate first = parse(start, last.minusDays(29));
        if (first.isAfter(last)) throw new ServiceException("开始日期不能晚于结束日期");
        if (first.plusDays(366).isBefore(last)) throw new ServiceException("统计区间不能超过 366 天");
        return new Date[] { atStart(first), atStart(last.plusDays(1)) };
    }

    private static LocalDate parse(String value, LocalDate fallback)
    {
        if (value == null || value.isBlank()) return fallback;
        try { return LocalDate.parse(value.trim()); }
        catch (DateTimeParseException e) { throw new ServiceException("日期格式应为 yyyy-MM-dd"); }
    }

    private static Date atStart(LocalDate date) { return Date.from(date.atStartOfDay(ZONE).toInstant()); }

    private static String text(Date date) { return date.toInstant().atZone(ZONE).toLocalDate().toString(); }
}
