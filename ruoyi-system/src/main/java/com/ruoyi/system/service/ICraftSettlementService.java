package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.CraftSettleRequest;
import com.ruoyi.system.domain.CraftSettlement;

/**
 * 开台结算（PRD 7.4）：结束台位时按实际时长匹配套餐，生成消费单并发放积分。
 */
public interface ICraftSettlementService
{
    String CHANNEL_STORED = "STORED";
    String CHANNEL_MEITUAN = "MEITUAN";
    String CHANNEL_DOUYIN = "DOUYIN";
    String CHANNEL_ONSITE = "ONSITE";

    /** 结算窗口预览：开台信息、关联会员、实际时长、系统匹配套餐、可选套餐 */
    Map<String, Object> preview(Long seatId);

    /** 结束台位并结算 */
    CraftSettlement settle(CraftSettleRequest request, String username);

    /** 撤销结算（24 小时内），冲回积分 */
    void revoke(Long settleId, String reason, String username);

    List<CraftSettlement> selectSettlementList(CraftSettlement settlement);

    CraftSettlement selectSettlementById(Long settleId);

    List<CraftSettlement> selectMemberSettlements(Long memberId);
}
