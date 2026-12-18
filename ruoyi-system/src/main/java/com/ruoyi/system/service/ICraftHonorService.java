package com.ruoyi.system.service;

import java.util.Date;
import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.CraftMemberTitle;
import com.ruoyi.system.domain.CraftRankEntry;
import com.ruoyi.system.domain.CraftTitle;

/**
 * 悬赏经验值、信用分、称号、排行榜（PRD 7.7.6、7.7.7、7.8）。
 */
public interface ICraftHonorService
{
    String BOARD_TAKER = "TAKER";
    String BOARD_PUBLISHER = "PUBLISHER";

    /** 悬赏完成后记经验值并检查等级称号升级；同一悬赏同一角色只记一次 */
    void addExp(Long memberId, String role, Long bountyId, int exp, Date time);

    /** 扣信用分（违约），低于阈值时禁止发布和接单 */
    void penalize(Long memberId, String reason, Long bountyId, String operator);

    /** 互评影响接单人信用分（PRD 7.7.6） */
    void rateTaker(Long takerId, int stars, Long bountyId);

    /** 会员是否处于禁止发布和接单期 */
    void assertNotBanned(Long memberId);

    List<CraftTitle> selectTitleList(CraftTitle title);
    void saveTitle(CraftTitle title);
    void deleteTitle(Long titleId);
    List<CraftMemberTitle> selectMemberTitles(Long memberId, Long titleId, boolean activeOnly);
    void grantAssigned(Long memberId, Long titleId, String operator);
    void revokeMemberTitle(Long id, String operator);
    /** 会员佩戴称号；id 为空表示恢复默认（最高等级称号） */
    void wear(Long memberId, Long id);
    /** 会员当前展示的称号，没有时返回 null */
    CraftMemberTitle displayTitle(Long memberId);

    /** 会员称号页：已获得称号、佩戴情况、下一等级进度 */
    Map<String, Object> titleCenter(Long memberId);

    /** 实时榜单；periodType = MONTH / QUARTER / ALL */
    List<CraftRankEntry> liveRank(String board, String periodType, int limit);
    CraftRankEntry myRank(String board, String periodType, Long memberId);

    /** 结算上一周期榜单并存档、发奖、授予荣誉称号；已结算的周期跳过。now 用于计算“上一周期” */
    int settlePreviousPeriods(Date now, String operator);
    List<String> archivePeriods();
    List<CraftRankEntry> archive(String periodKey, String board);
    void grantReward(Long archiveId, String operator);
    void revokeReward(Long archiveId, String operator);

    /** 过期称号取消佩戴 */
    int expireTitles(Date now);
}
