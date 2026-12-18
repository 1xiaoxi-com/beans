package com.ruoyi.system.mapper;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.CraftSettlement;
import com.ruoyi.system.domain.CraftSettlementItem;

public interface CraftSettlementMapper
{
    List<CraftSettlement> selectSettlementList(CraftSettlement settlement);
    CraftSettlement selectSettlementById(Long settleId);
    CraftSettlement selectSettlementForUpdate(Long settleId);
    List<CraftSettlementItem> selectItemsBySettleId(Long settleId);
    int insertSettlement(CraftSettlement settlement);
    int insertItem(CraftSettlementItem item);
    int updateDeduct(@Param("settleId") Long settleId, @Param("amount") BigDecimal amount, @Param("gift") BigDecimal gift,
            @Param("rebate") BigDecimal rebate, @Param("principal") BigDecimal principal);
    int revokeSettlement(@Param("settleId") Long settleId, @Param("revokeBy") String revokeBy, @Param("revokeReason") String revokeReason, @Param("revokeTime") Date revokeTime);
    /** 小程序消费记录：只查当前会员 */
    List<CraftSettlement> selectMemberSettlements(Long memberId);
}
