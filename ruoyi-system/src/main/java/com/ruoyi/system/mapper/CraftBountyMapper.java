package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.CraftBounty;
import com.ruoyi.system.domain.CraftBountyAppeal;
import com.ruoyi.system.domain.CraftBountyApply;
import com.ruoyi.system.domain.CraftBountyComment;
import com.ruoyi.system.domain.CraftBountyDeposit;
import com.ruoyi.system.domain.CraftBountyEvidence;
import com.ruoyi.system.domain.CraftBountyProgress;
import com.ruoyi.system.domain.CraftBountyReview;

public interface CraftBountyMapper
{
    int insertBounty(CraftBounty bounty);
    CraftBounty selectBountyById(Long bountyId);
    CraftBounty selectBountyForUpdate(Long bountyId);
    List<CraftBounty> selectBountyList(CraftBounty bounty);
    /** 悬赏大厅：待接单、未过截止时间；sort = NEW / REWARD / DEADLINE */
    List<CraftBounty> selectHall(@Param("q") CraftBounty query, @Param("sort") String sort, @Param("minReward") Integer minReward, @Param("maxReward") Integer maxReward, @Param("now") Date now);
    /** 我的悬赏：role = PUBLISHER 我发布的 / TAKER 我接的 */
    List<CraftBounty> selectMine(@Param("memberId") Long memberId, @Param("role") String role, @Param("status") String status);
    int countPublishing(Long memberId);
    int countTaking(Long memberId);
    /** 状态迁移：只有当前状态匹配才更新，保证并发下只有一个请求成功 */
    int updateStatus(@Param("bountyId") Long bountyId, @Param("from") String from, @Param("to") String to);
    int updateBounty(CraftBounty bounty);
    /** 驳回后编辑重提：覆盖内容字段并将状态从 REJECTED 重置为 REVIEWING */
    int resubmitBounty(CraftBounty bounty);
    List<Long> selectExpiredIds(Date now);
    List<Long> selectAutoConfirmIds(Date before);

    /** 制作中、已过截止时间、这个截止时间还没有提醒过的悬赏 */
    List<Long> selectOverdueRemindIds(Date now);

    /** 记下已经提醒过的截止时间；返回 1 表示这次需要发提醒 */
    int markOverdueReminded(Long bountyId);

    int insertApply(CraftBountyApply apply);
    CraftBountyApply selectApply(@Param("bountyId") Long bountyId, @Param("memberId") Long memberId);
    List<CraftBountyApply> selectApplies(Long bountyId);
    int updateApplyStatus(@Param("applyId") Long applyId, @Param("from") String from, @Param("to") String to);
    int updateOtherApplies(@Param("bountyId") Long bountyId, @Param("exceptMemberId") Long exceptMemberId, @Param("to") String to);
    int resetApplies(@Param("bountyId") Long bountyId);

    int insertProgress(CraftBountyProgress progress);
    List<CraftBountyProgress> selectProgress(Long bountyId);

    int insertDeposit(CraftBountyDeposit deposit);
    List<CraftBountyDeposit> selectDeposits(Long bountyId);

    int insertAppeal(CraftBountyAppeal appeal);
    CraftBountyAppeal selectOpenAppeal(Long bountyId);
    CraftBountyAppeal selectAppealForUpdate(Long appealId);
    List<CraftBountyAppeal> selectAppealList(CraftBountyAppeal appeal);
    List<CraftBountyAppeal> selectAppealsByBounty(Long bountyId);
    int updateAppealRuling(CraftBountyAppeal appeal);
    int insertEvidence(CraftBountyEvidence evidence);
    List<CraftBountyEvidence> selectEvidences(Long appealId);

    int insertReview(CraftBountyReview review);
    List<CraftBountyReview> selectReviews(Long bountyId);

    int insertComment(CraftBountyComment comment);
    List<CraftBountyComment> selectComments(Long bountyId);
}
