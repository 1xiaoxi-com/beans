package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.CraftMemberTitle;
import com.ruoyi.system.domain.CraftRankEntry;
import com.ruoyi.system.domain.CraftTitle;

/** 经验值、信用分、称号、排行榜 */
public interface CraftHonorMapper
{
    int insertExp(@Param("memberId") Long memberId, @Param("role") String role, @Param("bountyId") Long bountyId, @Param("exp") int exp, @Param("time") Date time);
    int sumExp(@Param("memberId") Long memberId, @Param("role") String role);

    int changeCredit(@Param("memberId") Long memberId, @Param("delta") int delta);
    int selectCredit(Long memberId);
    int insertCreditLog(@Param("memberId") Long memberId, @Param("delta") int delta, @Param("after") int after, @Param("reason") String reason,
            @Param("bountyId") Long bountyId, @Param("operator") String operator, @Param("time") Date time);
    int banMember(@Param("memberId") Long memberId, @Param("until") Date until);
    int addDefault(Long memberId);

    List<CraftTitle> selectTitleList(CraftTitle title);
    CraftTitle selectTitleById(Long titleId);
    List<CraftTitle> selectLevelTitles();
    CraftTitle selectHonorTitle(@Param("board") String board, @Param("period") String period);
    int insertTitle(CraftTitle title);
    int updateTitle(CraftTitle title);
    int deleteTitle(Long titleId);
    int countHolders(Long titleId);

    List<CraftMemberTitle> selectMemberTitles(@Param("memberId") Long memberId, @Param("titleId") Long titleId, @Param("activeOnly") boolean activeOnly);
    CraftMemberTitle selectMemberTitleById(Long id);
    int countActiveTitle(@Param("memberId") Long memberId, @Param("titleId") Long titleId, @Param("periodKey") String periodKey);
    int insertMemberTitle(CraftMemberTitle title);
    int revokeMemberTitle(Long id);
    /** 会员当前展示的称号：佩戴的优先，否则最高等级称号 */
    CraftMemberTitle selectDisplayTitle(Long memberId);
    int wearTitle(@Param("memberId") Long memberId, @Param("id") Long id);
    /** 取消佩戴已过期或已收回的称号 */
    int clearExpiredWorn(Date now);

    /** 实时榜单：board = TAKER 按经验值 / PUBLISHER 按发布完成数；since 为空表示总榜 */
    List<CraftRankEntry> selectLiveRank(@Param("board") String board, @Param("since") Date since, @Param("until") Date until, @Param("limit") int limit);
    CraftRankEntry selectMyRank(@Param("board") String board, @Param("since") Date since, @Param("until") Date until, @Param("memberId") Long memberId);

    int countArchive(String periodKey);
    int insertArchive(CraftRankEntry entry);
    List<CraftRankEntry> selectArchive(@Param("periodKey") String periodKey, @Param("board") String board);
    List<String> selectArchivePeriods();
    CraftRankEntry selectArchiveForUpdate(Long archiveId);
    int updateArchiveReward(@Param("archiveId") Long archiveId, @Param("from") String from, @Param("to") String to, @Param("by") String by, @Param("time") Date time);
}
