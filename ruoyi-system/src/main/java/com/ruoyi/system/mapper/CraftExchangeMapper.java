package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.CraftExchangeGoods;
import com.ruoyi.system.domain.CraftExchangeOrder;

public interface CraftExchangeMapper
{
    List<CraftExchangeGoods> selectGoodsList(CraftExchangeGoods goods);
    /** 小程序展示：已上架，按排序号 */
    List<CraftExchangeGoods> selectActiveGoods();
    CraftExchangeGoods selectGoodsById(Long goodsId);
    CraftExchangeGoods selectGoodsForUpdate(Long goodsId);
    int insertGoods(CraftExchangeGoods goods);
    int updateGoods(CraftExchangeGoods goods);
    int deleteGoodsByIds(Long[] goodsIds);
    /** 库存变动：扣减时要求库存足够 */
    int changeStock(@Param("goodsId") Long goodsId, @Param("delta") int delta);

    /** 会员该商品未取消的兑换数量（待领取 + 已领取），用于限兑 */
    int countMemberActive(@Param("goodsId") Long goodsId, @Param("memberId") Long memberId);
    int insertOrder(CraftExchangeOrder order);
    List<CraftExchangeOrder> selectOrderList(CraftExchangeOrder order);
    CraftExchangeOrder selectOrderById(Long orderId);
    CraftExchangeOrder selectOrderForUpdate(Long orderId);
    int updatePicked(@Param("orderId") Long orderId, @Param("pickBy") String pickBy, @Param("pickTime") Date pickTime);
    int updateCancelled(@Param("orderId") Long orderId, @Param("status") String status, @Param("cancelBy") String cancelBy,
            @Param("reason") String reason, @Param("cancelTime") Date cancelTime);
    List<Long> selectExpiredIds(Date now);
    /** 领取截止时间早于 before、未提醒过的待领取兑换单 */
    List<CraftExchangeOrder> selectRemindOrders(Date before);
    int markReminded(Long orderId);
}
