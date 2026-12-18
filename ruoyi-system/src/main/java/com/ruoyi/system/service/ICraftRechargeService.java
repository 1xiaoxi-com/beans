package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.CraftAgreement;
import com.ruoyi.system.domain.CraftRechargeOrder;
import com.ruoyi.system.domain.CraftRechargePackage;

/**
 * 充值套餐、充值订单、协议，以及微信支付充值流程（PRD 7.5.1）。
 */
public interface ICraftRechargeService
{
    /** 支付订单有效期（分钟），超时未支付自动关闭 */
    int PAY_EXPIRE_MINUTES = 15;

    List<CraftRechargePackage> selectPackageList(CraftRechargePackage pkg);
    CraftRechargePackage selectPackageById(Long packageId);
    List<CraftRechargePackage> selectActivePackages();
    int insertPackage(CraftRechargePackage pkg);
    int updatePackage(CraftRechargePackage pkg);
    int deletePackageByIds(Long[] packageIds);

    List<CraftRechargeOrder> selectOrderList(CraftRechargeOrder order);

    /** 微信支付是否已开通（配置齐全） */
    boolean payEnabled();

    /**
     * 按套餐创建充值订单并向微信下单，返回 orderNo 和 wx.requestPayment 需要的参数。
     * 要求已绑定手机号；套餐必须上架且在活动时间内；金额、赠送一律取服务端套餐，不信任前端。
     */
    Map<String, Object> createOrder(Long memberId, Long packageId);

    /** 会员查询自己的订单；待支付订单会向微信查单补单，回调丢失时也能到账 */
    CraftRechargeOrder queryOrder(Long memberId, String orderNo);

    /**
     * 支付成功入账：本金、赠送金、赠送积分，写站内消息。
     * 订单行加锁、只有待支付才入账，回调重复到达只生效一次；金额与订单不符时拒绝。
     *
     * @param totalFen 微信返回的实付金额（分）
     */
    void completePaid(String orderNo, String transactionId, long totalFen, String operator);

    /** 回调入口：验签解密后按交易状态入账 */
    void handlePayNotify(Map<String, Object> resource);

    /** 关闭超过有效期仍未支付的订单：先向微信查单，已支付则补单入账，否则关单 */
    int closeExpired();

    /** 门店线下代充：店员收款后按指定充值套餐入账本金/赠金/赠积分，提现时走线下转账 */
    CraftRechargeOrder offlineRecharge(Long memberId, Long packageId, String payMethod, String remark, String operator);

    List<CraftAgreement> selectAgreements();
    CraftAgreement selectAgreement(String code);
    void updateAgreement(String code, String content, String operator);
}
