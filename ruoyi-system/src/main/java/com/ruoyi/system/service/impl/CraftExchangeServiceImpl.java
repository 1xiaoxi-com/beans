package com.ruoyi.system.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.system.domain.CraftExchangeGoods;
import com.ruoyi.system.domain.CraftExchangeOrder;
import com.ruoyi.system.domain.CraftMessage;
import com.ruoyi.system.domain.CraftMember;
import com.ruoyi.system.mapper.CraftExchangeMapper;
import com.ruoyi.system.mapper.CraftMemberMapper;
import com.ruoyi.system.service.ICraftExchangeService;
import com.ruoyi.system.service.ICraftMessageService;
import com.ruoyi.system.service.ICraftPointsService;
import com.ruoyi.system.service.ICraftRuleService;

@Service
public class CraftExchangeServiceImpl implements ICraftExchangeService
{
    private static final int NAME_MAX = 30;

    /** 负积分期间不能兑换（PRD 7.5.2 第 4 条） */
    private static final String NEGATIVE_POINTS = "积分为负，暂时不能兑换";

    @Autowired
    private CraftExchangeMapper exchangeMapper;

    @Autowired
    private CraftMemberMapper memberMapper;

    @Autowired
    private ICraftPointsService pointsService;

    @Autowired
    private ICraftMessageService messageService;

    @Autowired
    private ICraftRuleService ruleService;

    /** 通过代理调用自身，定时任务里每张兑换单单独一个事务 */
    @Lazy
    @Autowired
    private ICraftExchangeService self;

    // ===== 商品 =====

    @Override public List<CraftExchangeGoods> selectGoodsList(CraftExchangeGoods goods) { return exchangeMapper.selectGoodsList(goods); }

    @Override public CraftExchangeGoods selectGoodsById(Long goodsId) { return exchangeMapper.selectGoodsById(goodsId); }

    @Override
    @Transactional
    public int insertGoods(CraftExchangeGoods goods)
    {
        validate(goods);
        goods.setCreateTime(new Date());
        return exchangeMapper.insertGoods(goods);
    }

    @Override
    @Transactional
    public int updateGoods(CraftExchangeGoods goods)
    {
        if (goods.getGoodsId() == null || exchangeMapper.selectGoodsById(goods.getGoodsId()) == null) throw new ServiceException("兑换商品不存在");
        validate(goods);
        goods.setUpdateTime(new Date());
        return exchangeMapper.updateGoods(goods);
    }

    @Override
    @Transactional
    public int deleteGoodsByIds(Long[] goodsIds)
    {
        if (goodsIds == null || goodsIds.length == 0) throw new ServiceException("请选择兑换商品");
        // 软删除：兑换单保存的是商品快照
        return exchangeMapper.deleteGoodsByIds(goodsIds);
    }

    // ===== 小程序 =====

    @Override
    public List<Map<String, Object>> activeGoods(Long memberId)
    {
        int points = memberId == null ? 0 : pointsService.getAccount(memberId).getAvailable();
        List<Map<String, Object>> list = new ArrayList<>();
        for (CraftExchangeGoods g : exchangeMapper.selectActiveGoods())
        {
            int exchanged = memberId == null ? 0 : exchangeMapper.countMemberActive(g.getGoodsId(), memberId);
            Map<String, Object> item = new HashMap<>();
            item.put("goodsId", g.getGoodsId());
            item.put("name", g.getName());
            item.put("image", g.getImage());
            item.put("points", g.getPoints());
            item.put("stock", g.getStock());
            item.put("limitPerMember", g.getLimitPerMember());
            item.put("exchanged", exchanged);
            item.put("pointsEnough", points >= g.getPoints());
            // 不能兑换的原因，为空表示可以兑换
            item.put("disabledReason", g.getStock() <= 0 ? "已兑完"
                    : g.getLimitPerMember() > 0 && exchanged >= g.getLimitPerMember() ? "已达限兑数量"
                    : points < 0 ? NEGATIVE_POINTS
                    : points < g.getPoints() ? "积分不足" : "");
            list.add(item);
        }
        return list;
    }

    @Override
    @Transactional
    public CraftExchangeOrder exchange(Long memberId, Long goodsId)
    {
        CraftMember member = memberMapper.selectMemberById(memberId);
        if (member == null || CraftMember.STATUS_DISABLED.equals(member.getStatus())) throw new ServiceException("会员不存在或已停用");
        // 兑换商品前必须绑定手机号（PRD 7.1 第 3 条）
        if (member.getPhone() == null || member.getPhone().isEmpty()) throw new ServiceException("兑换商品前请先绑定手机号");
        // 商品行锁：并发兑换最后一件只有一人成功（PRD 7.9）
        CraftExchangeGoods goods = goodsId == null ? null : exchangeMapper.selectGoodsForUpdate(goodsId);
        if (goods == null || !CraftExchangeGoods.STATUS_ON.equals(goods.getStatus())) throw new ServiceException("该商品已下架");
        if (goods.getStock() <= 0) throw new ServiceException("该商品已兑完");
        if (goods.getLimitPerMember() != null && goods.getLimitPerMember() > 0
                && exchangeMapper.countMemberActive(goodsId, memberId) >= goods.getLimitPerMember())
        {
            throw new ServiceException("该商品每人限兑 " + goods.getLimitPerMember() + " 件，你已达上限");
        }
        int available = pointsService.getAccount(memberId).getAvailable();
        if (available < 0) throw new ServiceException(NEGATIVE_POINTS);
        if (available < goods.getPoints()) throw new ServiceException("积分不足");

        Date now = new Date();
        CraftExchangeOrder order = new CraftExchangeOrder();
        order.setOrderNo("E" + DateUtils.dateTimeNow(DateUtils.YYYYMMDDHHMMSS) + String.format("%04d", ThreadLocalRandom.current().nextInt(10000)));
        order.setMemberId(memberId);
        order.setGoodsId(goodsId);
        order.setGoodsName(goods.getName());
        order.setGoodsImage(goods.getImage());
        order.setPoints(goods.getPoints());
        order.setStatus(CraftExchangeOrder.PENDING);
        order.setExpireTime(new Date(now.getTime() + ruleService.getInt("craft.exchange.expireDays") * 86_400_000L));
        order.setCreateTime(now);
        exchangeMapper.insertOrder(order);
        // 扣积分与兑换单同时成功或回滚；库存按条件扣减，保证不会被扣成负数
        if (exchangeMapper.changeStock(goodsId, -1) != 1) throw new ServiceException("该商品已兑完");
        pointsService.changeAvailable(memberId, ICraftPointsService.BIZ_EXCHANGE, order.getOrderNo(), -goods.getPoints(),
                "兑换商品 · " + goods.getName(), "", null, false);
        return exchangeMapper.selectOrderById(order.getOrderId());
    }

    @Override
    public List<CraftExchangeOrder> myOrders(Long memberId, String status) { return exchangeMapper.selectOrderList(query(memberId, status)); }

    @Override
    @Transactional
    public void cancelByMember(Long memberId, Long orderId)
    {
        CraftExchangeOrder order = exchangeMapper.selectOrderForUpdate(orderId);
        if (order == null || !memberId.equals(order.getMemberId())) throw new ServiceException("兑换单不存在");
        cancel(order, CraftExchangeOrder.CANCELLED, "", "会员取消", "");
    }

    // ===== 后台 =====

    @Override public List<CraftExchangeOrder> selectOrderList(CraftExchangeOrder order) { return exchangeMapper.selectOrderList(order); }
    @Override public CraftExchangeOrder selectOrderById(Long orderId) { return exchangeMapper.selectOrderById(orderId); }

    @Override
    @Transactional
    public void pick(Long orderId, String operator)
    {
        CraftExchangeOrder order = exchangeMapper.selectOrderForUpdate(orderId);
        if (order == null) throw new ServiceException("兑换单不存在");
        if (!CraftExchangeOrder.PENDING.equals(order.getStatus())) throw new ServiceException("该兑换单不是待领取状态");
        if (order.getExpireTime().before(new Date())) throw new ServiceException("该兑换单已超过领取截止时间，请先取消并退回积分");
        if (exchangeMapper.updatePicked(orderId, operator, new Date()) != 1) throw new ServiceException("兑换单状态已变化");
        messageService.notify(order.getMemberId(), CraftMessage.EXCHANGE, "兑换商品已领取",
                order.getGoodsName() + " 已由门店核销，感谢惠顾", "/pages/exchange-orders/exchange-orders");
    }

    @Override
    @Transactional
    public void cancelByAdmin(Long orderId, String reason, String operator)
    {
        String value = reason == null ? "" : reason.trim();
        if (value.isEmpty()) throw new ServiceException("请填写取消原因");
        CraftExchangeOrder order = exchangeMapper.selectOrderForUpdate(orderId);
        if (order == null) throw new ServiceException("兑换单不存在");
        cancel(order, CraftExchangeOrder.CANCELLED, operator, value.length() > 200 ? value.substring(0, 200) : value, operator);
    }

    // ===== 定时任务 =====

    @Override
    public int expire(Date now)
    {
        int count = 0;
        for (Long id : exchangeMapper.selectExpiredIds(now))
        {
            try { count += self.expireOne(id, now); }
            catch (Exception e) { /* 单个失败不影响其他兑换单，下次任务重试 */ }
        }
        return count;
    }

    @Override
    @Transactional
    public int expireOne(Long orderId, Date now)
    {
        CraftExchangeOrder order = exchangeMapper.selectOrderForUpdate(orderId);
        if (order == null || !CraftExchangeOrder.PENDING.equals(order.getStatus()) || order.getExpireTime().after(now)) return 0;
        cancel(order, CraftExchangeOrder.EXPIRED, "system", "超过领取截止时间自动取消", "system");
        return 1;
    }

    @Override
    public int remind(Date now)
    {
        int days = ruleService.getInt("craft.exchange.remindDays");
        if (days <= 0) return 0;
        Date before = new Date(now.getTime() + days * 86_400_000L);
        int count = 0;
        for (CraftExchangeOrder order : exchangeMapper.selectRemindOrders(before))
        {
            if (order.getExpireTime().before(now)) continue;
            if (exchangeMapper.markReminded(order.getOrderId()) != 1) continue;
            String expire = new java.text.SimpleDateFormat("M 月 d 日 HH:mm").format(order.getExpireTime());
            messageService.notify(order.getMemberId(), CraftMessage.EXCHANGE, "兑换商品待领取",
                    "「" + order.getGoodsName() + "」请在 " + expire + " 前到店出示会员码领取，超时自动取消并退回积分",
                    "/pages/exchange-orders/exchange-orders");
            messageService.subscribe(order.getMemberId(), ICraftMessageService.SCENE_EXCHANGE_EXPIRE, "/pages/exchange-orders/exchange-orders",
                    Map.of("goods", order.getGoodsName(), "points", String.valueOf(order.getPoints()), "expire", expire, "tip", "请及时到店出示会员码领取"));
            count++;
        }
        return count;
    }

    // ===== 内部 =====

    /** 取消兑换单：退回积分、回补库存，写站内消息 */
    private void cancel(CraftExchangeOrder order, String status, String cancelBy, String reason, String operator)
    {
        if (!CraftExchangeOrder.PENDING.equals(order.getStatus())) throw new ServiceException("该兑换单不是待领取状态，不能取消");
        if (exchangeMapper.updateCancelled(order.getOrderId(), status, cancelBy, reason, new Date()) != 1) throw new ServiceException("兑换单状态已变化");
        exchangeMapper.changeStock(order.getGoodsId(), 1);
        pointsService.changeAvailable(order.getMemberId(), ICraftPointsService.BIZ_EXCHANGE_REFUND, order.getOrderNo(), order.getPoints(),
                "兑换取消退回 · " + order.getGoodsName(), operator, reason, false);
        messageService.notify(order.getMemberId(), CraftMessage.EXCHANGE,
                CraftExchangeOrder.EXPIRED.equals(status) ? "兑换商品已超时取消" : "兑换商品已取消",
                "「" + order.getGoodsName() + "」已取消，退回 " + order.getPoints() + " 积分", "/pages/exchange-orders/exchange-orders");
    }

    private CraftExchangeOrder query(Long memberId, String status)
    {
        CraftExchangeOrder query = new CraftExchangeOrder();
        query.setMemberId(memberId);
        query.setStatus(status);
        return query;
    }

    private static void validate(CraftExchangeGoods goods)
    {
        if (goods == null) throw new ServiceException("兑换商品不能为空");
        String name = goods.getName() == null ? "" : goods.getName().trim();
        if (name.isEmpty()) throw new ServiceException("请填写商品名称");
        if (name.length() > NAME_MAX) throw new ServiceException("商品名称不能超过 " + NAME_MAX + " 个字符");
        goods.setName(name);
        if (goods.getImage() == null) goods.setImage("");
        if (goods.getPoints() == null || goods.getPoints() <= 0) throw new ServiceException("所需积分必须大于 0");
        if (goods.getStock() == null || goods.getStock() < 0) throw new ServiceException("库存不能小于 0");
        if (goods.getLimitPerMember() == null || goods.getLimitPerMember() < 0) goods.setLimitPerMember(0);
        if (goods.getStatus() == null || !"01".contains(goods.getStatus())) throw new ServiceException("请选择上架状态");
        if (goods.getSortOrder() == null) goods.setSortOrder(0);
    }
}
