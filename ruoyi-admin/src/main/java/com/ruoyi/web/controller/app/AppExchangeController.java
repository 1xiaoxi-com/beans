package com.ruoyi.web.controller.app;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.LimitType;
import com.ruoyi.framework.security.context.AppMemberContextHolder;
import com.ruoyi.system.domain.CraftExchangeOrder;
import com.ruoyi.system.service.ICraftExchangeService;
import com.ruoyi.system.service.ICraftPointsService;
import com.ruoyi.system.service.ICraftRuleService;

/**
 * 小程序积分兑换（PRD 7.9）：浏览商品、兑换、我的兑换、取消。只显示当前会员的兑换单。
 */
@RestController
@RequestMapping("/app/exchange")
public class AppExchangeController extends BaseController
{
    @Autowired
    private ICraftExchangeService exchangeService;

    @Autowired
    private ICraftPointsService pointsService;

    @Autowired
    private ICraftRuleService ruleService;

    /** 可兑换商品：积分余额、商品、已兑换次数与不可兑换原因，以及兑换后的领取有效天数 */
    @GetMapping("/goods")
    public AjaxResult goods()
    {
        Long memberId = AppMemberContextHolder.getMemberId();
        Map<String, Object> result = new HashMap<>();
        result.put("points", pointsService.getAccount(memberId).getAvailable());
        result.put("goods", exchangeService.activeGoods(memberId));
        result.put("expireDays", ruleService.getInt("craft.exchange.expireDays"));
        return success(result);
    }

    /** 兑换：JSON 请求体 {goodsId} */
    @RateLimiter(key = "app_exchange:", time = 60, count = 20, limitType = LimitType.IP)
    @PostMapping("/order")
    public AjaxResult exchange(@RequestBody Map<String, Long> body)
    {
        CraftExchangeOrder order = exchangeService.exchange(AppMemberContextHolder.getMemberId(), body.get("goodsId"));
        Map<String, Object> item = new HashMap<>();
        item.put("orderId", order.getOrderId());
        item.put("orderNo", order.getOrderNo());
        item.put("goodsName", order.getGoodsName());
        item.put("points", order.getPoints());
        item.put("expireTime", order.getExpireTime());
        return success(item);
    }

    /** 我的兑换：status = PENDING 待领取 / PICKED 已领取 / CLOSED 已取消和超时 */
    @GetMapping("/order/list")
    public TableDataInfo orders(@RequestParam(required = false) String status)
    {
        startPage();
        List<CraftExchangeOrder> list = exchangeService.myOrders(AppMemberContextHolder.getMemberId(), status);
        return getDataTable(list);
    }

    @PostMapping("/order/{orderId}/cancel")
    public AjaxResult cancel(@PathVariable Long orderId)
    {
        exchangeService.cancelByMember(AppMemberContextHolder.getMemberId(), orderId);
        return success();
    }
}
