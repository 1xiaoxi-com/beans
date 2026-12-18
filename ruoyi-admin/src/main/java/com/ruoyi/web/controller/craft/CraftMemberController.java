package com.ruoyi.web.controller.craft;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.framework.web.service.AppTokenService;
import java.util.HashMap;
import java.util.Map;
import com.ruoyi.system.domain.CraftMember;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.system.domain.CraftBalanceAccount;
import com.ruoyi.system.domain.CraftBalanceLog;
import com.ruoyi.system.domain.CraftPointsLog;
import com.ruoyi.system.service.ICraftBalanceService;
import jakarta.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import com.ruoyi.system.service.ICraftPointsService;
import com.ruoyi.system.service.ICraftMemberCodeService;
import com.ruoyi.system.service.ICraftMemberService;

@RestController
@RequestMapping("/craft/member")
public class CraftMemberController extends BaseController
{
    @Autowired
    private ICraftMemberService memberService;

    @Autowired
    private AppTokenService appTokenService;

    @Autowired
    private ICraftPointsService pointsService;

    @Autowired
    private ICraftBalanceService balanceService;

    @Autowired
    private ICraftMemberCodeService memberCodeService;

    @Autowired
    private com.ruoyi.framework.web.service.WxMiniAppService wxMiniAppService;

    @PreAuthorize("@ss.hasPermi('craft:member:list')")
    @GetMapping("/list") public TableDataInfo list(CraftMember member) { startPage(); List<CraftMember> list = memberService.selectMemberList(member); return getDataTable(list); }

    /** 店员识别会员：扫会员码（一次性）或输入会员号 / 手机号。用于开台、结算关联会员。在结算窗口里扫会员码识别的（带 settleSeatId），会给当前操作员记一次只对该台位这一次开台有效的扫码凭证，供储值扣款核对。 */
    @PreAuthorize("@ss.hasPermi('craft:member:lookup')")
    @GetMapping("/lookup")
    public AjaxResult lookup(@RequestParam String keyword, @RequestParam(required = false) Long settleSeatId)
    {
        // 只有在结算窗口里（带着台位）用会员码识别的才记扫码凭证；开台、兑换核销等页面的识别不记
        boolean byCode = settleSeatId != null && memberCodeService.isMemberCode(keyword == null ? null : keyword.trim());
        CraftMember member = memberService.lookupMember(keyword);
        // 台位此刻没有开台时记不了凭证，按没有验过码返回，结算窗口会要求现扫
        boolean codeVerified = byCode && memberCodeService.markVerified(member.getMemberId(), getUsername(), settleSeatId);
        Map<String, Object> result = new HashMap<>();
        result.put("memberId", member.getMemberId());
        result.put("memberNo", member.getMemberNo());
        result.put("nickname", member.getNickname());
        result.put("avatar", member.getAvatar());
        result.put("points", pointsService.getAccount(member.getMemberId()).getAvailable());
        result.put("balance", balanceService.spendable(balanceService.getAccount(member.getMemberId())));
        // 结算窗口据此判断能不能选储值：使用余额前必须绑定手机号，字段名和结算预览里的会员信息一致
        result.put("phoneBound", member.getPhone() != null && !member.getPhone().isEmpty());
        result.put("codeVerified", codeVerified);
        return success(result);
    }

    /**
     * 门店物料二维码（PRD 6.1、7.1 第 1 条）：贴在桌面、前台立牌上的小程序码，扫码注册的会员来源记为「门店物料」，场景值就是物料编号。
     * 同一个编号只生成一次，之后直接返回已保存的图片。小程序发布线上版本后才能生成。
     */
    @PreAuthorize("@ss.hasPermi('craft:member:list')")
    @GetMapping("/store-qrcode")
    public AjaxResult storeQrcode(@RequestParam String name) throws Exception
    {
        String code = name == null ? "" : name.trim();
        // 小程序码的 scene 最多 32 个字符且不支持中文，去掉前缀 store_ 后留给编号 26 个
        if (!code.matches("[A-Za-z0-9_-]{1,26}")) throw new com.ruoyi.common.exception.ServiceException("物料编号只能用字母、数字、下划线和短横线，最多 26 个字符");
        String relative = "/store-qr/" + code + ".png";
        java.io.File file = new java.io.File(com.ruoyi.common.config.RuoYiConfig.getProfile() + relative);
        if (!file.exists())
        {
            byte[] image = wxMiniAppService.getUnlimitedQrCode("store_" + code, "pages/login/login");
            file.getParentFile().mkdirs();
            java.io.File temp = new java.io.File(file.getPath() + ".tmp");
            java.nio.file.Files.write(temp.toPath(), image);
            if (!temp.renameTo(file)) java.nio.file.Files.deleteIfExists(temp.toPath());
        }
        Map<String, Object> qrcode = new HashMap<>();
        qrcode.put("name", code);
        qrcode.put("url", com.ruoyi.common.constant.Constants.RESOURCE_PREFIX + relative);
        return success(qrcode);
    }

    @PreAuthorize("@ss.hasPermi('craft:member:points')")
    @GetMapping("/points/list")
    public TableDataInfo pointsList(CraftPointsLog log) { startPage(); return getDataTable(pointsService.selectLogList(log)); }

    @PreAuthorize("@ss.hasPermi('craft:member:export')")
    @Log(title = "积分流水", businessType = BusinessType.EXPORT)
    @PostMapping("/points/export")
    public void pointsExport(HttpServletResponse response, CraftPointsLog log) { new ExcelUtil<CraftPointsLog>(CraftPointsLog.class).exportExcel(response, pointsService.selectLogList(log), "积分流水"); }

    @PreAuthorize("@ss.hasPermi('craft:member:balance')")
    @GetMapping("/balance/list")
    public TableDataInfo balanceList(CraftBalanceLog log) { startPage(); return getDataTable(balanceService.selectLogList(log)); }

    @PreAuthorize("@ss.hasPermi('craft:member:export')")
    @Log(title = "余额流水", businessType = BusinessType.EXPORT)
    @PostMapping("/balance/export")
    public void balanceExport(HttpServletResponse response, CraftBalanceLog log) { new ExcelUtil<CraftBalanceLog>(CraftBalanceLog.class).exportExcel(response, balanceService.selectLogList(log), "余额流水"); }

    /** 会员资产：余额三部分、可用余额、积分 */
    @PreAuthorize("@ss.hasPermi('craft:member:list')")
    @GetMapping("/{memberId}/assets")
    public AjaxResult assets(@PathVariable Long memberId)
    {
        CraftBalanceAccount account = balanceService.getAccount(memberId);
        Map<String, Object> result = new HashMap<>();
        result.put("principal", account.getPrincipal());
        result.put("gift", account.getGift());
        result.put("rebate", account.getRebate());
        result.put("balance", balanceService.spendable(account));
        result.put("withdrawFrozen", account.getWithdrawFrozen());
        result.put("giftUsed", account.getGiftUsed());
        result.put("withdrawable", balanceService.withdrawable(account));
        result.put("points", pointsService.getAccount(memberId).getAvailable());
        result.put("frozenPoints", pointsService.getAccount(memberId).getFrozen());
        return success(result);
    }

    /** 手工调整余额（本金 / 赠送金 / 返利金）或积分，必须填写原因 */
    @PreAuthorize("@ss.hasPermi('craft:member:adjust')")
    @Log(title = "会员手工调整", businessType = BusinessType.UPDATE)
    @PostMapping("/{memberId}/adjust")
    public AjaxResult adjust(@PathVariable Long memberId, @RequestBody Map<String, String> body)
    {
        BigDecimal amount;
        try { amount = new BigDecimal(body.getOrDefault("amount", "").trim()); }
        catch (NumberFormatException e) { return error("请输入有效的调整数量"); }
        memberService.adjust(memberId, body.get("target"), amount, body.get("reason"), getUsername());
        return success();
    }

    /** 停用后立即作废该用户的小程序登录令牌。 */
    @PreAuthorize("@ss.hasPermi('craft:member:edit')") @Log(title = "小程序用户", businessType = BusinessType.UPDATE)
    @PutMapping("/{memberId}/status")
    public AjaxResult changeStatus(@PathVariable Long memberId, @RequestBody CraftMember member)
    {
        int rows = memberService.updateStatus(memberId, member.getStatus());
        if (CraftMember.STATUS_DISABLED.equals(member.getStatus())) appTokenService.removeByMember(memberId);
        return toAjax(rows);
    }
}
