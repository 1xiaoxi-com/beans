package com.ruoyi.system.mapper;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.CraftRechargeOrder;
import com.ruoyi.system.domain.CraftRechargePackage;

public interface CraftRechargeMapper
{
    List<CraftRechargePackage> selectPackageList(CraftRechargePackage pkg);
    CraftRechargePackage selectPackageById(Long packageId);
    /** 小程序展示：已上架且在活动时间内 */
    List<CraftRechargePackage> selectActivePackages(Date now);
    int insertPackage(CraftRechargePackage pkg);
    int updatePackage(CraftRechargePackage pkg);
    int deletePackageByIds(Long[] packageIds);

    List<CraftRechargeOrder> selectOrderList(CraftRechargeOrder order);
    /** 提现分摊：会员已支付且未退完的订单，按支付时间从新到旧，加行锁 */
    List<CraftRechargeOrder> selectRefundableOrdersForUpdate(Long memberId);
    /** 提现预览只读查询，不加锁 */
    List<CraftRechargeOrder> selectRefundableOrders(Long memberId);
    int insertOrder(CraftRechargeOrder order);
    CraftRechargeOrder selectOrderByNo(String orderNo);
    /** 支付回调、补单、关单都先锁订单行，保证同一订单只入账一次 */
    CraftRechargeOrder selectOrderByNoForUpdate(String orderNo);
    int markPaid(@Param("orderId") Long orderId, @Param("transactionId") String transactionId, @Param("payTime") Date payTime);
    int closeOrder(@Param("orderId") Long orderId, @Param("now") Date now);
    /** 创建时间早于 before 仍待支付的订单，用于超时补单或关单 */
    List<CraftRechargeOrder> selectExpiredPending(Date before);
    int addRefund(@Param("orderId") Long orderId, @Param("amount") BigDecimal amount, @Param("points") int points);
}
