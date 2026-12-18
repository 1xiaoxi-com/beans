package com.ruoyi.system.service;

import java.math.BigDecimal;
import java.util.List;
import com.ruoyi.system.domain.CraftBalanceAccount;
import com.ruoyi.system.domain.CraftBalanceLog;

/**
 * 余额账户（PRD 7.5.2）。余额 = 本金 + 赠送金 + 返利金，所有变动同时写账户和流水。
 */
public interface ICraftBalanceService
{
    String BIZ_SETTLE = "SETTLE";
    String BIZ_SETTLE_REVOKE = "SETTLE_REVOKE";
    String BIZ_REBATE = "REBATE";
    String BIZ_REBATE_REVOKE = "REBATE_REVOKE";
    String BIZ_ADJUST = "ADJUST";
    String BIZ_WITHDRAW = "WITHDRAW";

    /** 会员余额账户，未开户时返回全 0 账户 */
    CraftBalanceAccount getAccount(Long memberId);

    /** 可用于消费的余额：三部分合计，返利金为负时会减少可用余额 */
    BigDecimal spendable(CraftBalanceAccount account);

    /**
     * 消费扣款，按赠送金 → 返利金 → 本金的顺序扣减。余额不足时抛出异常。
     * 返回的流水里 change* 为负数，即本次从各部分扣了多少，撤销时按此退回。
     */
    CraftBalanceLog deduct(Long memberId, String bizType, String bizNo, BigDecimal amount, String title, String operator);

    /**
     * 按指定的三部分变动入账（撤销退回、返利到账、返利冲回、后台调整）。同一业务单号只生效一次。
     *
     * @param allowNegativeRebate 返利冲回时允许返利金为负
     */
    CraftBalanceLog change(Long memberId, String bizType, String bizNo, BigDecimal principal, BigDecimal gift, BigDecimal rebate,
            String title, String operator, String remark, boolean allowNegativeRebate);

    List<CraftBalanceLog> selectLogList(CraftBalanceLog log);

    /** 可提现金额（PRD 7.5.2 第 3 条）：本金 − 已使用赠送金 − 返利金欠额，小于 0 按 0 */
    BigDecimal withdrawable(CraftBalanceAccount account);

    /** 冻结（正数）或解冻（负数）本金，提现审核期间冻结的本金不能消费 */
    void changeFrozen(Long memberId, BigDecimal delta);

    /** 提现审核通过时调用：解除冻结、已使用赠送金记为已扣回 */
    void settleWithdraw(Long memberId, BigDecimal frozen);
}
