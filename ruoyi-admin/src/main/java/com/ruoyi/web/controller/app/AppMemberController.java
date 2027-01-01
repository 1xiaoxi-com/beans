package com.ruoyi.web.controller.app;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.LimitType;
import com.ruoyi.framework.security.context.AppMemberContextHolder;
import com.ruoyi.framework.web.service.WxMiniAppService;
import com.ruoyi.system.domain.CraftBalanceAccount;
import com.ruoyi.system.domain.CraftBalanceLog;
import com.ruoyi.system.domain.CraftInvite;
import com.ruoyi.system.domain.CraftMember;
import com.ruoyi.system.domain.CraftPointsAccount;
import com.ruoyi.system.domain.CraftPointsLog;
import com.ruoyi.system.domain.CraftSettlement;
import com.ruoyi.system.service.ICraftBalanceService;
import com.ruoyi.system.service.ICraftInviteService;
import com.ruoyi.system.service.ICraftMemberCodeService;
import com.ruoyi.system.service.ICraftMemberService;
import com.ruoyi.system.service.ICraftRuleService;
import com.ruoyi.system.service.impl.CraftInviteServiceImpl;
import com.ruoyi.system.service.ICraftPointsService;
import com.ruoyi.system.service.ICraftSettlementService;

/**
 * 小程序会员中心：会员码、资产、积分明细、消费记录。所有数据只按当前登录会员查询。
 */
@RestController
@RequestMapping("/app/member")
public class AppMemberController extends BaseController
{
    @Autowired
    private ICraftMemberCodeService memberCodeService;

    @Autowired
    private ICraftPointsService pointsService;

    @Autowired
    private ICraftSettlementService settlementService;

    @Autowired
    private ICraftBalanceService balanceService;

    @Autowired
    private ICraftInviteService inviteService;

    @Autowired
    private ICraftMemberService memberService;

    @Autowired
    private ICraftRuleService ruleService;

    @Autowired
    private WxMiniAppService wxMiniAppService;

    /** 刷新会员码：每次调用签发新码，旧码立即作废 */
    @RateLimiter(key = "app_member_code:", time = 60, count = 30, limitType = LimitType.IP)
    @PostMapping("/code")
    public AjaxResult code()
    {
        return success(memberCodeService.issue(AppMemberContextHolder.getMemberId()));
    }

    /** 会员码页轮询：当前展示的码是不是刚被店员扫过（核销）。扫过后返回 used=true，小程序据此立即换新码 */
    @GetMapping("/code/status")
    public AjaxResult codeStatus(@RequestParam String code)
    {
        Map<String, Object> result = new HashMap<>();
        result.put("used", memberCodeService.isUsed(AppMemberContextHolder.getMemberId(), code));
        return success(result);
    }

    /** 资产：余额（本金 / 赠送金 / 返利金）、可用积分、冻结积分 */
    @GetMapping("/assets")
    public AjaxResult assets()
    {
        Long memberId = AppMemberContextHolder.getMemberId();
        CraftPointsAccount account = pointsService.getAccount(memberId);
        CraftBalanceAccount balance = balanceService.getAccount(memberId);
        Map<String, Object> result = new HashMap<>();
        result.put("points", account.getAvailable());
        result.put("frozenPoints", account.getFrozen());
        result.put("totalEarned", account.getTotalEarned());
        result.put("balance", balanceService.spendable(balance));
        result.put("principal", balance.getPrincipal());
        result.put("gift", balance.getGift());
        result.put("rebate", balance.getRebate());
        result.put("withdrawable", balanceService.withdrawable(balance));
        result.put("withdrawFrozen", balance.getWithdrawFrozen());
        return success(result);
    }

    /** 余额明细 */
    @GetMapping("/balance")
    public TableDataInfo balance()
    {
        CraftBalanceLog query = new CraftBalanceLog();
        query.setMemberId(AppMemberContextHolder.getMemberId());
        startPage();
        List<CraftBalanceLog> list = balanceService.selectLogList(query);
        TableDataInfo table = getDataTable(list);
        table.setRows(list.stream().map(log -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", log.getLogId());
            item.put("title", log.getTitle());
            item.put("change", log.getChangePrincipal().add(log.getChangeGift()).add(log.getChangeRebate()));
            item.put("principal", log.getChangePrincipal());
            item.put("gift", log.getChangeGift());
            item.put("rebate", log.getChangeRebate());
            item.put("balance", log.getPrincipalAfter().add(log.getGiftAfter()).add(log.getRebateAfter()));
            item.put("time", log.getCreateTime());
            return item;
        }).toList());
        return table;
    }

    /** 邀请好友：邀请码、分享路径、统计、规则（PRD 7.6.1） */
    @GetMapping("/invite")
    public AjaxResult invite()
    {
        Long memberId = AppMemberContextHolder.getMemberId();
        CraftMember member = memberService.selectMemberById(memberId);
        Map<String, Object> result = new HashMap<>();
        result.put("inviteCode", member.getMemberNo());
        result.put("sharePath", "/pages/login/login?inviteCode=" + member.getMemberNo());
        result.put("stats", inviteService.stats(memberId));
        Map<String, Object> rules = new HashMap<>();
        rules.put("firstReward", ruleService.getDecimal("craft.invite.firstReward"));
        rules.put("newcomerPoints", ruleService.getInt("craft.invite.newcomerPoints"));
        rules.put("rate", ruleService.getDecimal("craft.invite.rate.STORED"));
        result.put("rules", rules);
        return success(result);
    }

    /** 邀请小程序码：首次生成后保存到上传目录，之后直接返回地址（PRD 7.6.1 不重复生成） */
    @RateLimiter(key = "app_invite_qr:", time = 60, count = 10, limitType = LimitType.IP)
    @GetMapping("/invite/qrcode")
    public AjaxResult inviteQrcode() throws Exception
    {
        CraftMember member = memberService.selectMemberById(AppMemberContextHolder.getMemberId());
        String relative = "/invite/" + member.getMemberNo() + ".png";
        File file = new File(RuoYiConfig.getProfile() + relative);
        if (!file.exists())
        {
            byte[] image = wxMiniAppService.getUnlimitedQrCode("invite_" + member.getMemberNo(), "pages/login/login");
            file.getParentFile().mkdirs();
            File temp = new File(file.getPath() + ".tmp");
            Files.write(temp.toPath(), image);
            if (!temp.renameTo(file)) Files.deleteIfExists(temp.toPath());
        }
        return success(Map.of("url", Constants.RESOURCE_PREFIX + relative));
    }

    /** 我的邀请：头像、脱敏昵称、注册时间、是否到店、为我贡献的返利（PRD 7.6.4） */
    @GetMapping("/invitees")
    public TableDataInfo invitees()
    {
        CraftInvite query = new CraftInvite();
        query.setInviterId(AppMemberContextHolder.getMemberId());
        startPage();
        List<CraftInvite> list = inviteService.selectInviteList(query);
        TableDataInfo table = getDataTable(list);
        table.setRows(list.stream().map(i -> {
            Map<String, Object> item = new HashMap<>();
            item.put("avatar", i.getInviteeAvatar());
            item.put("nickname", CraftInviteServiceImpl.maskName(i.getInviteeNickname() == null || i.getInviteeNickname().isEmpty() ? "微信用户" : i.getInviteeNickname()));
            item.put("bindTime", i.getBindTime());
            item.put("arrived", i.getFirstSettleId() != null);
            item.put("rebate", i.getRebateTotal() == null ? BigDecimal.ZERO : i.getRebateTotal());
            return item;
        }).toList());
        return table;
    }

    @GetMapping("/points")
    public TableDataInfo points()
    {
        CraftPointsLog query = new CraftPointsLog();
        query.setMemberId(AppMemberContextHolder.getMemberId());
        startPage();
        List<CraftPointsLog> list = pointsService.selectLogList(query);
        TableDataInfo table = getDataTable(list);
        table.setRows(list.stream().map(log -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", log.getLogId());
            item.put("title", log.getTitle());
            item.put("change", log.getChangeAvailable());
            item.put("balance", log.getAvailableAfter());
            item.put("time", log.getCreateTime());
            return item;
        }).toList());
        return table;
    }

    @GetMapping("/settlements")
    public TableDataInfo settlements()
    {
        startPage();
        List<CraftSettlement> list = settlementService.selectMemberSettlements(AppMemberContextHolder.getMemberId());
        TableDataInfo table = getDataTable(list);
        table.setRows(list.stream().map(s -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", s.getSettleId());
            item.put("settleNo", s.getSettleNo());
            item.put("seatName", s.getSeatName());
            item.put("bizType", s.getBizType());
            item.put("openTime", s.getOpenTime());
            item.put("actualMinutes", s.getActualMinutes());
            item.put("packages", s.getItems() == null ? List.of() : s.getItems().stream().map(i -> i.getPackageName()).toList());
            item.put("payChannel", s.getPayChannel());
            item.put("couponName", s.getCouponName());
            item.put("couponDiscount", s.getCouponDiscount());
            item.put("deductAmount", s.getDeductAmount());
            item.put("cashAmount", s.getCashAmount());
            item.put("points", s.getPoints());
            item.put("status", s.getStatus());
            return item;
        }).toList());
        return table;
    }
}
