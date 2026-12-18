package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.CraftInvite;
import com.ruoyi.system.domain.CraftRebate;
import com.ruoyi.system.domain.CraftSettlement;

/**
 * 邀请拉新与返利（PRD 7.6）。只有一级邀请，返利以不可提现的返利金计入邀请人余额。
 */
public interface ICraftInviteService
{
    /** 新会员首次注册时绑定邀请人；邀请码无效、邀请人已停用或是自己时按无邀请人处理，不报错 */
    void bindOnRegister(Long inviteeId, String inviteCode);

    /** 结算完成后发放返利与新人礼，必须在结算事务内调用 */
    void onSettled(CraftSettlement settlement, String operator);

    /** 结算撤销后冲回返利与新人礼，必须在撤销事务内调用 */
    void onSettleRevoked(CraftSettlement settlement, String operator);

    /** 疑似刷单审核：通过则补发待审核返利，作废则作废待审核返利 */
    void review(Long inviteeId, boolean pass, String remark, String operator);

    List<CraftInvite> selectInviteList(CraftInvite invite);

    /** 按邀请人汇总邀请人数、到店人数和累计返利（PRD 8.5） */
    List<java.util.Map<String, Object>> selectInviterSummary(CraftInvite invite);

    List<CraftRebate> selectRebateList(CraftRebate rebate);

    /** 我的邀请：已邀请人数、已到店人数、累计返利 */
    Map<String, Object> stats(Long inviterId);
}
