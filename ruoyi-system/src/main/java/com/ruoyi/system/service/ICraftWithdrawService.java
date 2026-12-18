package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.CraftWithdraw;

/**
 * 本金提现（PRD 7.5.2）：会员申请 → 冻结 → 门店审核 → 按充值订单分摊退款 → 打款登记。
 */
public interface ICraftWithdrawService
{
    /** 提现预览：本金、扣回赠送金、抵扣返利金欠额、可提现金额、将清零的赠送金 */
    Map<String, Object> preview(Long memberId);

    /** 会员申请提现，固定为当前全部可提现金额，并冻结该金额 */
    CraftWithdraw apply(Long memberId);

    /** 会员撤回待审核的提现申请，解冻本金 */
    void cancel(Long memberId, Long withdrawId);

    /** 审核通过：结算余额、扣回赠送积分、按订单生成退款明细 */
    void approve(Long withdrawId, String operator);

    /** 驳回：解冻，必须填写原因 */
    void reject(Long withdrawId, String reason, String operator);

    /** 登记线下转账到账；全部明细到账后提现完成 */
    void registerOffline(Long itemId, String transferMethod, String voucher, String operator);

    /** 审核通过（事务已提交）后，对待处理的原路退款明细向微信发起退款；返回发起的笔数，微信支付未开通时为 0 */
    int startRefunds(Long withdrawId);

    /** 对失败的原路退款明细重新发起退款（使用新的退款单号） */
    void retryRefund(Long itemId, String operator);

    /** 微信退款回调入口：验签解密后的明文，按退款状态更新明细 */
    void handleRefundNotify(Map<String, Object> resource);

    /** 微信退款结果落库：SUCCESS 到账，CLOSED / ABNORMAL 等记为失败，PROCESSING 不处理；重复调用只生效一次 */
    void applyRefundResult(String refundNo, String wechatStatus);

    /** 向微信补查退款中的明细，补上丢失的回调；返回已确定结果的笔数 */
    int syncRefunds();

    List<CraftWithdraw> selectWithdrawList(CraftWithdraw withdraw);

    CraftWithdraw selectWithdrawById(Long withdrawId);
}
