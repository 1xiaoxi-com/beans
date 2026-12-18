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
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.LimitType;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.framework.security.context.AppMemberContextHolder;
import com.ruoyi.system.domain.CraftAgreement;
import com.ruoyi.system.domain.CraftRechargeOrder;
import com.ruoyi.system.domain.CraftWithdraw;
import com.ruoyi.system.service.ICraftRechargeService;
import com.ruoyi.system.service.ICraftWithdrawService;

/**
 * 小程序充值与提现。充值走微信支付：下单、查单、支付回调；商户号未配置时 payEnabled 为 false，充值页保持「暂未开放」。
 */
@RestController
@RequestMapping("/app/wallet")
public class AppWalletController extends BaseController
{
    @Autowired
    private ICraftRechargeService rechargeService;

    @Autowired
    private ICraftWithdrawService withdrawService;

    /** 充值套餐：已上架且在活动时间内；payEnabled 表示是否已接入微信支付 */
    @GetMapping("/packages")
    public AjaxResult packages()
    {
        List<Map<String, Object>> list = rechargeService.selectActivePackages().stream().map(p -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", p.getPackageId());
            item.put("amount", p.getAmount());
            item.put("giftAmount", p.getGiftAmount());
            item.put("giftPoints", p.getGiftPoints());
            item.put("badge", p.getBadge());
            item.put("endTime", p.getEndTime());
            return item;
        }).toList();
        Map<String, Object> result = new HashMap<>();
        result.put("packages", list);
        result.put("payEnabled", rechargeService.payEnabled());
        return success(result);
    }

    /** 充值下单：只接收套餐 id，金额和赠送取服务端套餐；返回 orderNo 和 wx.requestPayment 参数 */
    @RateLimiter(key = "app_recharge:", time = 60, count = 10, limitType = LimitType.IP)
    @PostMapping("/recharge/order")
    public AjaxResult createRechargeOrder(@RequestBody Map<String, Object> body)
    {
        Object packageId = body == null ? null : body.get("packageId");
        if (!(packageId instanceof Number)) throw new ServiceException("请选择充值套餐");
        return success(rechargeService.createOrder(AppMemberContextHolder.getMemberId(), ((Number) packageId).longValue()));
    }

    /** 查询自己的充值订单；待支付订单会向微信查单补单，支付完成后小程序轮询此接口确认到账 */
    @GetMapping("/recharge/order/{orderNo}")
    public AjaxResult rechargeOrder(@PathVariable String orderNo)
    {
        CraftRechargeOrder order = rechargeService.queryOrder(AppMemberContextHolder.getMemberId(), orderNo);
        Map<String, Object> item = new HashMap<>();
        item.put("orderNo", order.getOrderNo());
        item.put("amount", order.getAmount());
        item.put("giftAmount", order.getGiftAmount());
        item.put("giftPoints", order.getGiftPoints());
        item.put("status", order.getStatus());
        item.put("payTime", order.getPayTime());
        return success(item);
    }

    /** 协议正文：USER / PRIVACY / STORED / BOUNTY */
    @GetMapping("/agreement/{code}")
    public AjaxResult agreement(@PathVariable String code)
    {
        CraftAgreement agreement = rechargeService.selectAgreement(code);
        if (agreement == null) throw new ServiceException("协议不存在");
        Map<String, Object> result = new HashMap<>();
        result.put("title", agreement.getTitle());
        result.put("content", agreement.getContent());
        result.put("updateTime", agreement.getUpdateTime());
        return success(result);
    }

    /** 提现预览：可提现金额与计算明细 */
    @GetMapping("/withdraw/preview")
    public AjaxResult withdrawPreview() { return success(withdrawService.preview(AppMemberContextHolder.getMemberId())); }

    /** 申请提现：固定为全部可提现金额 */
    @RateLimiter(key = "app_withdraw:", time = 60, count = 5, limitType = LimitType.IP)
    @PostMapping("/withdraw")
    public AjaxResult withdraw() { return success(toItem(withdrawService.apply(AppMemberContextHolder.getMemberId()))); }

    /** 会员撤回待审核的提现申请 */
    @PostMapping("/withdraw/{withdrawId}/cancel")
    public AjaxResult cancelWithdraw(@PathVariable Long withdrawId)
    {
        withdrawService.cancel(AppMemberContextHolder.getMemberId(), withdrawId);
        return success();
    }

    @GetMapping("/withdraw/list")
    public TableDataInfo withdrawList()
    {
        CraftWithdraw query = new CraftWithdraw();
        query.setMemberId(AppMemberContextHolder.getMemberId());
        startPage();
        List<CraftWithdraw> list = withdrawService.selectWithdrawList(query);
        TableDataInfo table = getDataTable(list);
        table.setRows(list.stream().map(this::toItem).toList());
        return table;
    }

    private Map<String, Object> toItem(CraftWithdraw w)
    {
        Map<String, Object> item = new HashMap<>();
        item.put("id", w.getWithdrawId());
        item.put("withdrawNo", w.getWithdrawNo());
        item.put("amount", w.getAmount());
        item.put("giftUsed", w.getGiftUsed());
        item.put("rebateDebt", w.getRebateDebt());
        item.put("clawedPoints", w.getClawedPoints());
        item.put("status", w.getStatus());
        item.put("applyTime", w.getApplyTime());
        item.put("rejectReason", w.getRejectReason());
        item.put("completeTime", w.getCompleteTime());
        return item;
    }
}
