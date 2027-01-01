package com.ruoyi.system.service.impl;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.CraftMember;
import com.ruoyi.system.domain.CraftMemberTitle;
import com.ruoyi.system.domain.CraftRankEntry;
import com.ruoyi.system.domain.CraftTitle;
import com.ruoyi.system.mapper.CraftHonorMapper;
import com.ruoyi.system.mapper.CraftMemberMapper;
import com.ruoyi.system.service.ICraftHonorService;
import com.ruoyi.system.service.ICraftPointsService;
import com.ruoyi.system.service.ICraftRuleService;

@Service
public class CraftHonorServiceImpl implements ICraftHonorService
{
    private static final ZoneId ZONE = ZoneId.systemDefault();
    private static final Set<String> TYPES = Set.of(CraftTitle.LEVEL, CraftTitle.HONOR, CraftTitle.ASSIGNED);
    /** 称号名称不能使用的字样（PRD 7.8.2 第 5 条）；指定称号由门店配置，允许「官方认证」这类门店授予的称号 */
    private static final String[] FORBIDDEN_WORDS = { "微信", "腾讯", "政府" };

    @Autowired
    private CraftHonorMapper honorMapper;

    @Autowired
    private CraftMemberMapper memberMapper;

    @Autowired
    private ICraftPointsService pointsService;

    @Autowired
    private ICraftRuleService ruleService;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void addExp(Long memberId, String role, Long bountyId, int exp, Date time)
    {
        if (exp <= 0) return;
        if (honorMapper.insertExp(memberId, role, bountyId, exp, time) == 0) return;
        // 等级称号按累计经验值（发布 + 接单）自动升级，只升不降
        int total = honorMapper.sumExp(memberId, null);
        for (CraftTitle level : honorMapper.selectLevelTitles())
        {
            if (level.getExpThreshold() != null && total >= level.getExpThreshold() && honorMapper.countActiveTitle(memberId, level.getTitleId(), null) == 0)
            {
                insertTitle(memberId, level, level.getName(), "LEVEL", null, "", time, null);
            }
        }
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void penalize(Long memberId, String reason, Long bountyId, String operator)
    {
        int penalty = ruleService.getInt("craft.credit.defaultPenalty");
        honorMapper.addDefault(memberId);
        if (penalty <= 0) return;
        honorMapper.changeCredit(memberId, -penalty);
        int after = honorMapper.selectCredit(memberId);
        Date now = new Date();
        honorMapper.insertCreditLog(memberId, -penalty, after, reason, bountyId, operator, now);
        if (after < ruleService.getInt("craft.credit.threshold"))
        {
            honorMapper.banMember(memberId, new Date(now.getTime() + ruleService.getInt("craft.credit.banDays") * 86_400_000L));
        }
    }

    /** 星级对应的信用分变动：5 星 +2，4 星 +1，3 星不变，2 星 −3，1 星 −5 */
    private static final int[] STAR_CREDIT = { 0, -5, -3, 0, 1, 2 };

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void rateTaker(Long takerId, int stars, Long bountyId)
    {
        int delta = STAR_CREDIT[stars];
        if (delta == 0) return;
        honorMapper.changeCredit(takerId, delta);
        int after = honorMapper.selectCredit(takerId);
        Date now = new Date();
        honorMapper.insertCreditLog(takerId, delta, after, "悬赏评价 " + stars + " 星", bountyId, "", now);
        if (delta < 0 && after < ruleService.getInt("craft.credit.threshold"))
        {
            honorMapper.banMember(takerId, new Date(now.getTime() + ruleService.getInt("craft.credit.banDays") * 86_400_000L));
        }
    }

    @Override
    public void assertNotBanned(Long memberId)
    {
        CraftMember member = memberMapper.selectMemberById(memberId);
        if (member != null && member.getBannedUntil() != null && member.getBannedUntil().after(new Date()))
        {
            throw new ServiceException("信用分过低，" + new SimpleDateFormat("yyyy-MM-dd HH:mm").format(member.getBannedUntil()) + " 前不能发布或接取悬赏");
        }
    }

    @Override public List<CraftTitle> selectTitleList(CraftTitle title) { return honorMapper.selectTitleList(title); }
    @Override public List<CraftMemberTitle> selectMemberTitles(Long memberId, Long titleId, boolean activeOnly) { return honorMapper.selectMemberTitles(memberId, titleId, activeOnly); }

    @Override
    public void saveTitle(CraftTitle title)
    {
        if (title == null || title.getName() == null || title.getName().isBlank()) throw new ServiceException("请填写称号名称");
        title.setName(title.getName().trim());
        if (title.getName().length() > 30) throw new ServiceException("称号名称不能超过 30 个字符");
        for (String word : FORBIDDEN_WORDS) if (title.getName().contains(word)) throw new ServiceException("称号名称不能包含「" + word + "」");
        if (title.getColor() == null || !title.getColor().matches("#[0-9A-Fa-f]{6}")) throw new ServiceException("请选择称号颜色");
        if (!"1".equals(title.getStatus())) title.setStatus("0");
        CraftTitle existing = title.getTitleId() == null ? null : honorMapper.selectTitleById(title.getTitleId());
        if (title.getTitleId() != null && existing == null) throw new ServiceException("称号不存在");
        String type = existing != null ? existing.getType() : title.getType();
        if (type == null || !TYPES.contains(type)) throw new ServiceException("称号类型无效");
        title.setType(type);
        switch (type)
        {
            case CraftTitle.LEVEL -> {
                if (title.getExpThreshold() == null || title.getExpThreshold() < 0) throw new ServiceException("请填写经验值门槛");
                title.setBoard(null);
                title.setPeriod(null);
                title.setValidDays(null);
            }
            case CraftTitle.HONOR -> {
                if (!BOARD_TAKER.equals(title.getBoard()) && !BOARD_PUBLISHER.equals(title.getBoard())) throw new ServiceException("请选择榜单");
                if (!"MONTH".equals(title.getPeriod()) && !"QUARTER".equals(title.getPeriod())) throw new ServiceException("请选择榜单周期");
                title.setExpThreshold(null);
                title.setValidDays(null);
            }
            default -> {
                if (title.getValidDays() != null && title.getValidDays() <= 0) title.setValidDays(null);
                title.setExpThreshold(null);
                title.setBoard(null);
                title.setPeriod(null);
            }
        }
        if (existing == null)
        {
            title.setCreateTime(new Date());
            honorMapper.insertTitle(title);
        }
        else
        {
            title.setUpdateTime(new Date());
            honorMapper.updateTitle(title);
        }
    }

    @Override
    public void deleteTitle(Long titleId)
    {
        if (honorMapper.countHolders(titleId) > 0) throw new ServiceException("已有会员获得该称号，不能删除，可改为停用");
        honorMapper.deleteTitle(titleId);
    }

    @Override
    @Transactional
    public void grantAssigned(Long memberId, Long titleId, String operator)
    {
        CraftTitle title = honorMapper.selectTitleById(titleId);
        if (title == null || !CraftTitle.ASSIGNED.equals(title.getType())) throw new ServiceException("只能授予指定称号");
        if (!"0".equals(title.getStatus())) throw new ServiceException("该称号已停用");
        if (memberMapper.selectMemberById(memberId) == null) throw new ServiceException("会员不存在");
        if (honorMapper.countActiveTitle(memberId, titleId, null) > 0) throw new ServiceException("该会员已有这个称号");
        Date now = new Date();
        Date expire = title.getValidDays() == null ? null : new Date(now.getTime() + title.getValidDays() * 86_400_000L);
        insertTitle(memberId, title, title.getName(), "ASSIGN", null, operator, now, expire);
    }

    @Override
    @Transactional
    public void revokeMemberTitle(Long id, String operator)
    {
        CraftMemberTitle title = honorMapper.selectMemberTitleById(id);
        if (title == null) throw new ServiceException("会员称号不存在");
        // 门店只能收回指定称号；荣誉称号到期自动失效，等级称号只升不降（PRD 7.8.2）
        if (!CraftTitle.ASSIGNED.equals(title.getType())) throw new ServiceException("只能收回指定称号");
        if (honorMapper.revokeMemberTitle(id) != 1) throw new ServiceException("该称号已收回");
        honorMapper.clearExpiredWorn(new Date());
    }

    @Override
    public void wear(Long memberId, Long id)
    {
        if (id != null)
        {
            CraftMemberTitle title = honorMapper.selectMemberTitleById(id);
            Date now = new Date();
            if (title == null || !memberId.equals(title.getMemberId()) || Boolean.TRUE.equals(title.getRevoked())
                    || (title.getExpireTime() != null && !title.getExpireTime().after(now))) throw new ServiceException("该称号不可佩戴");
        }
        honorMapper.wearTitle(memberId, id);
    }

    @Override
    public CraftMemberTitle displayTitle(Long memberId) { return honorMapper.selectDisplayTitle(memberId); }

    @Override
    public Map<String, Object> titleCenter(Long memberId)
    {
        Map<String, Object> result = new HashMap<>();
        CraftMember member = memberMapper.selectMemberById(memberId);
        int exp = honorMapper.sumExp(memberId, null);
        List<CraftMemberTitle> titles = honorMapper.selectMemberTitles(memberId, null, true);
        result.put("titles", titles);
        result.put("wornId", member == null ? null : member.getWornTitleId());
        result.put("exp", exp);
        CraftTitle next = honorMapper.selectLevelTitles().stream().filter(t -> t.getExpThreshold() != null && t.getExpThreshold() > exp).findFirst().orElse(null);
        result.put("nextLevel", next == null ? null : Map.of("name", next.getName(), "threshold", next.getExpThreshold(), "need", next.getExpThreshold() - exp));
        return result;
    }

    @Override
    public List<CraftRankEntry> liveRank(String board, String periodType, int limit)
    {
        Date[] range = currentRange(periodType);
        return honorMapper.selectLiveRank(checkBoard(board), range[0], range[1], limit);
    }

    @Override
    public CraftRankEntry myRank(String board, String periodType, Long memberId)
    {
        Date[] range = currentRange(periodType);
        return honorMapper.selectMyRank(checkBoard(board), range[0], range[1], memberId);
    }

    @Override
    @Transactional
    public int settlePreviousPeriods(Date now, String operator)
    {
        LocalDate today = now.toInstant().atZone(ZONE).toLocalDate();
        LocalDate monthStart = today.withDayOfMonth(1).minusMonths(1);
        int settled = settle("MONTH", String.format("%d-%02d", monthStart.getYear(), monthStart.getMonthValue()), monthStart, monthStart.plusMonths(1),
                monthStart.getMonthValue() + "月", operator);
        LocalDate quarterStart = today.withDayOfMonth(1).withMonth(((today.getMonthValue() - 1) / 3) * 3 + 1).minusMonths(3);
        int q = (quarterStart.getMonthValue() - 1) / 3 + 1;
        settled += settle("QUARTER", quarterStart.getYear() + "-Q" + q, quarterStart, quarterStart.plusMonths(3), "Q" + q, operator);
        return settled;
    }

    /** 结算一个周期：两个榜单各取前三存档；月榜前三发积分；有荣誉称号配置时授予，有效期到下一周期结束 */
    private int settle(String periodType, String periodKey, LocalDate start, LocalDate end, String periodLabel, String operator)
    {
        if (honorMapper.countArchive(periodKey) > 0) return 0;
        Date since = toDate(start), until = toDate(end);
        Date expire = toDate("MONTH".equals(periodType) ? end.plusMonths(1) : end.plusMonths(3));
        boolean autoGrant = ruleService.getInt("craft.rank.autoGrant") == 1;
        int count = 0;
        for (String board : List.of(BOARD_TAKER, BOARD_PUBLISHER))
        {
            CraftTitle honor = honorMapper.selectHonorTitle(board, periodType);
            for (CraftRankEntry entry : honorMapper.selectLiveRank(board, since, until, 3))
            {
                entry.setPeriodType(periodType);
                entry.setPeriodKey(periodKey);
                entry.setBoard(board);
                // 积分奖励只发月榜（PRD 7.8.1），接单榜、发布榜前三名都发
                int points = "MONTH".equals(periodType) ? ruleService.getInt("craft.rank.reward" + entry.getRankNo()) : 0;
                entry.setRewardPoints(points);
                entry.setRewardStatus(points <= 0 ? "NONE" : autoGrant ? "GRANTED" : "PENDING");
                honorMapper.insertArchive(entry);
                if (points > 0 && autoGrant)
                {
                    honorMapper.updateArchiveReward(entry.getArchiveId(), "GRANTED", "GRANTED", operator, new Date());
                    pointsService.changeAvailable(entry.getMemberId(), ICraftPointsService.BIZ_RANK_REWARD, "RK" + entry.getArchiveId(), points,
                            periodLabel + (BOARD_TAKER.equals(board) ? "接单榜" : "发布榜") + "第 " + entry.getRankNo() + " 名奖励", operator, null, false);
                }
                if (honor != null)
                {
                    String name = honor.getName().replace("{period}", periodLabel).replace("{rank}", String.valueOf(entry.getRankNo()));
                    if (name.length() > 30) name = name.substring(0, 30);
                    insertTitle(entry.getMemberId(), honor, name, "RANK", periodKey, operator, new Date(), expire);
                }
                count++;
            }
        }
        return count;
    }

    @Override public List<String> archivePeriods() { return honorMapper.selectArchivePeriods(); }
    @Override public List<CraftRankEntry> archive(String periodKey, String board) { return honorMapper.selectArchive(periodKey, board); }

    @Override
    @Transactional
    public void grantReward(Long archiveId, String operator)
    {
        CraftRankEntry entry = honorMapper.selectArchiveForUpdate(archiveId);
        if (entry == null) throw new ServiceException("榜单记录不存在");
        if (honorMapper.updateArchiveReward(archiveId, "PENDING", "GRANTED", operator, new Date()) != 1) throw new ServiceException("该奖励不是待发放状态");
        pointsService.changeAvailable(entry.getMemberId(), ICraftPointsService.BIZ_RANK_REWARD, "RK" + archiveId, entry.getRewardPoints(),
                entry.getPeriodKey() + " 榜单第 " + entry.getRankNo() + " 名奖励", operator, null, false);
    }

    @Override
    @Transactional
    public void revokeReward(Long archiveId, String operator)
    {
        CraftRankEntry entry = honorMapper.selectArchiveForUpdate(archiveId);
        if (entry == null) throw new ServiceException("榜单记录不存在");
        if (honorMapper.updateArchiveReward(archiveId, "GRANTED", "REVOKED", operator, new Date()) != 1) throw new ServiceException("该奖励不是已发放状态");
        pointsService.changeAvailable(entry.getMemberId(), ICraftPointsService.BIZ_RANK_REVOKE, "RK" + archiveId, -entry.getRewardPoints(),
                "榜单奖励撤回", operator, null, true);
    }

    @Override
    public int expireTitles(Date now) { return honorMapper.clearExpiredWorn(now); }

    private void insertTitle(Long memberId, CraftTitle title, String name, String source, String periodKey, String operator, Date time, Date expire)
    {
        CraftMemberTitle mt = new CraftMemberTitle();
        mt.setMemberId(memberId);
        mt.setTitleId(title.getTitleId());
        mt.setTitleName(name);
        mt.setType(title.getType());
        mt.setColor(title.getColor());
        mt.setSource(source);
        mt.setPeriodKey(periodKey);
        mt.setGrantBy(operator);
        mt.setGrantTime(time);
        mt.setExpireTime(expire);
        honorMapper.insertMemberTitle(mt);
    }

    private String checkBoard(String board)
    {
        if (!BOARD_TAKER.equals(board) && !BOARD_PUBLISHER.equals(board)) throw new ServiceException("榜单类型无效");
        return board;
    }

    /** 当前周期的起止时间；总榜返回 [null, null] */
    private Date[] currentRange(String periodType)
    {
        LocalDate today = LocalDate.now(ZONE);
        if ("MONTH".equals(periodType))
        {
            LocalDate start = today.withDayOfMonth(1);
            return new Date[] { toDate(start), toDate(start.plusMonths(1)) };
        }
        if ("QUARTER".equals(periodType))
        {
            LocalDate start = today.withDayOfMonth(1).withMonth(((today.getMonthValue() - 1) / 3) * 3 + 1);
            return new Date[] { toDate(start), toDate(start.plusMonths(3)) };
        }
        return new Date[] { null, null };
    }

    private static Date toDate(LocalDate date) { return Date.from(LocalDateTime.of(date, LocalTime.MIDNIGHT).atZone(ZONE).toInstant()); }
}
