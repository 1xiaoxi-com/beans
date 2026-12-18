package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.CraftInvite;
import com.ruoyi.system.domain.CraftRebate;

public interface CraftInviteMapper
{
    int insertInvite(CraftInvite invite);
    CraftInvite selectInviteForUpdate(Long inviteeId);
    List<CraftInvite> selectInviteList(CraftInvite invite);

    /** 按邀请人汇总：inviterId、inviterNo、inviterNickname、inviteCount、arrivedCount、rebateTotal */
    List<Map<String, Object>> selectInviterSummary(CraftInvite invite);
    int countInvitesSince(@Param("inviterId") Long inviterId, @Param("since") Date since);
    int updateFirstSettle(@Param("inviteeId") Long inviteeId, @Param("settleId") Long settleId, @Param("settleTime") Date settleTime);
    int clearFirstSettle(@Param("inviteeId") Long inviteeId, @Param("settleId") Long settleId);
    int updateRisk(@Param("inviteeId") Long inviteeId, @Param("riskStatus") String riskStatus, @Param("riskReason") String riskReason);
    int reviewInvite(@Param("inviteeId") Long inviteeId, @Param("riskStatus") String riskStatus, @Param("reviewBy") String reviewBy,
            @Param("reviewTime") Date reviewTime, @Param("reviewRemark") String reviewRemark);

    int insertRebate(CraftRebate rebate);
    CraftRebate selectRebateBySettleForUpdate(Long settleId);
    List<CraftRebate> selectRebatesByInviteeForUpdate(@Param("inviteeId") Long inviteeId, @Param("status") String status);
    int countEffectiveRebates(Long inviteeId);
    int updateRebateStatus(@Param("rebateId") Long rebateId, @Param("fromStatus") String fromStatus, @Param("status") String status,
            @Param("updateBy") String updateBy, @Param("updateTime") Date updateTime);
    List<CraftRebate> selectRebateList(CraftRebate rebate);

    /** 我的邀请：已邀请人数、已到店人数、累计返利 */
    Map<String, Object> selectInviteStats(Long inviterId);
}
