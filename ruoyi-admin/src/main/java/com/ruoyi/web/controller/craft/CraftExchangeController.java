package com.ruoyi.web.controller.craft;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.CraftExchangeGoods;
import com.ruoyi.system.domain.CraftExchangeOrder;
import com.ruoyi.system.service.ICraftExchangeService;

/** 积分兑换：兑换商品、兑换订单（PRD 8.4） */
@RestController
@RequestMapping("/craft/exchange")
public class CraftExchangeController extends BaseController
{
    @Autowired
    private ICraftExchangeService exchangeService;

    @PreAuthorize("@ss.hasPermi('craft:exchange:list')")
    @GetMapping("/goods/list")
    public TableDataInfo goodsList(CraftExchangeGoods goods)
    {
        startPage();
        return getDataTable(exchangeService.selectGoodsList(goods));
    }

    @PreAuthorize("@ss.hasPermi('craft:exchange:list')")
    @GetMapping("/goods/{goodsId}")
    public AjaxResult getGoods(@PathVariable Long goodsId) { return success(exchangeService.selectGoodsById(goodsId)); }

    @PreAuthorize("@ss.hasPermi('craft:exchange:add')")
    @Log(title = "兑换商品", businessType = BusinessType.INSERT)
    @PostMapping("/goods")
    public AjaxResult addGoods(@Validated @RequestBody CraftExchangeGoods goods)
    {
        goods.setCreateBy(getUsername());
        return toAjax(exchangeService.insertGoods(goods));
    }

    @PreAuthorize("@ss.hasPermi('craft:exchange:edit')")
    @Log(title = "兑换商品", businessType = BusinessType.UPDATE)
    @PutMapping("/goods")
    public AjaxResult editGoods(@Validated @RequestBody CraftExchangeGoods goods)
    {
        goods.setUpdateBy(getUsername());
        return toAjax(exchangeService.updateGoods(goods));
    }

    @PreAuthorize("@ss.hasPermi('craft:exchange:remove')")
    @Log(title = "兑换商品", businessType = BusinessType.DELETE)
    @DeleteMapping("/goods/{goodsIds}")
    public AjaxResult removeGoods(@PathVariable Long[] goodsIds) { return toAjax(exchangeService.deleteGoodsByIds(goodsIds)); }

    @PreAuthorize("@ss.hasPermi('craft:exchange:list')")
    @GetMapping("/order/list")
    public TableDataInfo orderList(CraftExchangeOrder order)
    {
        startPage();
        List<CraftExchangeOrder> list = exchangeService.selectOrderList(order);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('craft:exchange:list')")
    @GetMapping("/order/{orderId}")
    public AjaxResult getOrder(@PathVariable Long orderId) { return success(exchangeService.selectOrderById(orderId)); }

    /** 核销领取：扫会员码找到待领取兑换单后确认 */
    @PreAuthorize("@ss.hasPermi('craft:exchange:pick')")
    @Log(title = "兑换核销", businessType = BusinessType.UPDATE)
    @PostMapping("/order/{orderId}/pick")
    public AjaxResult pick(@PathVariable Long orderId)
    {
        exchangeService.pick(orderId, getUsername());
        return success();
    }

    /** 门店取消并退回积分 */
    @PreAuthorize("@ss.hasPermi('craft:exchange:cancel')")
    @Log(title = "取消兑换", businessType = BusinessType.UPDATE)
    @PostMapping("/order/{orderId}/cancel")
    public AjaxResult cancel(@PathVariable Long orderId, @RequestBody(required = false) java.util.Map<String, String> body)
    {
        exchangeService.cancelByAdmin(orderId, body == null ? null : body.get("reason"), getUsername());
        return success();
    }
}
