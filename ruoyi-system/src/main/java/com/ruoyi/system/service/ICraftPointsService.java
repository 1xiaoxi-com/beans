package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.CraftPointsAccount;
import com.ruoyi.system.domain.CraftPointsLog;

/**
 * 积分账户。所有变动都经过 {@link #change}，同时写账户和流水。
 */
public interface ICraftPointsService
{
    String BIZ_SETTLE = "SETTLE";
    String BIZ_SETTLE_REVOKE = "SETTLE_REVOKE";
    String BIZ_ADJUST = "ADJUST";
    String BIZ_NEWCOMER = "NEWCOMER";
    String BIZ_WITHDRAW = "WITHDRAW";
    String BIZ_BOUNTY_FREEZE = "BOUNTY_FREEZE";
    String BIZ_BOUNTY_UNFREEZE = "BOUNTY_UNFREEZE";
    String BIZ_BOUNTY_PAY = "BOUNTY_PAY";
    String BIZ_BOUNTY_INCOME = "BOUNTY_INCOME";
    String BIZ_RANK_REWARD = "RANK_REWARD";
    String BIZ_RANK_REVOKE = "RANK_REVOKE";
    String BIZ_NEWCOMER_REVOKE = "NEWCOMER_REVOKE";
    String BIZ_EXCHANGE = "EXCHANGE";
    String BIZ_EXCHANGE_REFUND = "EXCHANGE_REFUND";

    /** 会员积分账户，未开户时返回全 0 账户 */
    CraftPointsAccount getAccount(Long memberId);

    /**
     * 变动可用积分。同一「业务类型 + 业务单号 + 会员」只生效一次，重复调用返回已有流水。
     *
     * @param allowNegative 是否允许可用积分扣成负数（撤销冲回时允许）
     */
    CraftPointsLog changeAvailable(Long memberId, String bizType, String bizNo, int amount, String title, String operator, String remark, boolean allowNegative);

    List<CraftPointsLog> selectLogList(CraftPointsLog log);

    /**
     * 同时变动可用积分和冻结积分（悬赏冻结、解冻、从冻结中支付）。同一业务单号只生效一次。
     * 可用积分不能扣成负数（负积分期间不能发布悬赏，PRD 7.5.2 第 4 条），冻结积分不能小于 0。
     */
    CraftPointsLog changeWithFrozen(Long memberId, String bizType, String bizNo, int changeAvailable, int changeFrozen, String title, String operator, String remark);
}
