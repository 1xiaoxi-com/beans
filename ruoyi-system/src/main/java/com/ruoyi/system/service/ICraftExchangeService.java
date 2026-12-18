package com.ruoyi.system.service;

import java.util.Date;
import java.util.List;
import com.ruoyi.system.domain.CraftExchangeGoods;
import com.ruoyi.system.domain.CraftExchangeOrder;

/**
 * 积分兑换（PRD 7.9、8.4）：兑换时扣积分、减库存、生成待领取兑换单；到店核销领取；取消、超时退回积分并回补库存。
 */
public interface ICraftExchangeService
{
    // ===== 商品（后台） =====
    List<CraftExchangeGoods> selectGoodsList(CraftExchangeGoods goods);
    CraftExchangeGoods selectGoodsById(Long goodsId);
    int insertGoods(CraftExchangeGoods goods);
    int updateGoods(CraftExchangeGoods goods);
    int deleteGoodsByIds(Long[] goodsIds);

    // ===== 小程序 =====
    /** 上架商品，附会员已兑换次数与可兑状态 */
    List<java.util.Map<String, Object>> activeGoods(Long memberId);

    /** 兑换：扣积分、减库存、生成待领取兑换单。库存不足、积分不足、超过限兑时失败 */
    CraftExchangeOrder exchange(Long memberId, Long goodsId);

    List<CraftExchangeOrder> myOrders(Long memberId, String status);

    /** 会员在领取前取消兑换，积分退回、库存回补 */
    void cancelByMember(Long memberId, Long orderId);

    // ===== 后台订单 =====
    List<CraftExchangeOrder> selectOrderList(CraftExchangeOrder order);
    CraftExchangeOrder selectOrderById(Long orderId);

    /** 店员核销领取 */
    void pick(Long orderId, String operator);

    /** 门店取消并退回积分 */
    void cancelByAdmin(Long orderId, String reason, String operator);

    // ===== 定时任务 =====
    /** 超过领取截止时间未领取的兑换单，取消并退回积分、回补库存 */
    int expire(Date now);
    int expireOne(Long orderId, Date now);

    /** 领取截止前提醒（站内消息），每单只提醒一次 */
    int remind(Date now);
}
