package com.ruoyi.web.controller.app;

import java.util.Date;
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
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.LimitType;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.file.FileUploadUtils;
import com.ruoyi.common.utils.file.MimeTypeUtils;
import com.ruoyi.framework.security.context.AppMemberContextHolder;
import com.ruoyi.system.domain.CraftBounty;
import com.ruoyi.system.domain.CraftBountyApply;
import com.ruoyi.system.domain.CraftRankEntry;
import com.ruoyi.system.service.ICraftBountyService;
import com.ruoyi.system.service.ICraftContentSecurity;
import com.ruoyi.system.service.ICraftHonorService;
import com.ruoyi.system.service.ICraftRuleService;

/**
 * 小程序拼豆悬赏、排行榜、称号（PRD 7.7、7.8）。不返回任何人的手机号，昵称以外不暴露会员信息。
 */
@RestController
@RequestMapping("/app/bounty")
public class AppBountyController extends BaseController
{
    @Autowired
    private ICraftBountyService bountyService;

    @Autowired
    private ICraftHonorService honorService;

    @Autowired
    private ICraftRuleService ruleService;

    @Autowired
    private ICraftContentSecurity contentSecurity;

    /** 上传悬赏参考图、进度照片、申诉证据，返回 /profile/... 地址。保存前先过微信图片内容安全检测（PRD 7.7.2 第 3 条、10 节第 5 条） */
    @RateLimiter(key = "app_bounty_upload:", time = 60, count = 40, limitType = LimitType.IP)
    @PostMapping("/upload")
    public AjaxResult upload(@RequestParam("file") MultipartFile file) throws Exception
    {
        if (file == null || file.isEmpty()) throw new ServiceException("请选择图片");
        if (file.getSize() > 10 * 1024 * 1024L) throw new ServiceException("图片不能超过 10MB");
        // 命中风险的、读不出来的（不是图片或格式不支持）都不保存；只有微信接口不可用时不阻断上传（和文本检测一样）
        String checked = contentSecurity.checkImage(file.getBytes());
        if (checked.startsWith("无法识别")) throw new ServiceException("图片无法识别，请换一张 JPG 或 PNG 图片");
        if (checked.startsWith("风险")) throw new ServiceException("图片未通过内容安全检测，请更换图片");
        String url = FileUploadUtils.upload(RuoYiConfig.getUploadPath() + "/bounty", file, MimeTypeUtils.IMAGE_EXTENSION, true);
        return success(Map.of("url", url));
    }

    /** 悬赏大厅：sort = NEW 最新 / REWARD 奖励最高 / DEADLINE 即将截止 */
    @GetMapping("/hall")
    public TableDataInfo hall(String difficulty, String beadSize, Integer minReward, Integer maxReward, String sort)
    {
        CraftBounty query = new CraftBounty();
        query.setDifficulty(difficulty);
        query.setBeadSize(beadSize);
        startPage();
        List<CraftBounty> list = bountyService.hall(query, sort, minReward, maxReward);
        TableDataInfo table = getDataTable(list);
        table.setRows(list.stream().map(this::card).toList());
        return table;
    }

    /** 我的悬赏：role = PUBLISHER 我发布的 / TAKER 我接的（含申请中）；status 逗号分隔 */
    @GetMapping("/mine")
    public TableDataInfo mine(@RequestParam String role, String status)
    {
        startPage();
        List<CraftBounty> list = bountyService.mine(me(), role, status);
        TableDataInfo table = getDataTable(list);
        table.setRows(list.stream().map(this::card).toList());
        return table;
    }

    /** 发布页显示的规则数字：最低奖励积分 */
    @GetMapping("/rules")
    public AjaxResult rules()
    {
        return success(Map.of("minReward", ruleService.getInt("craft.bounty.minReward")));
    }

    @GetMapping("/{bountyId}")
    public AjaxResult detail(@PathVariable Long bountyId)
    {
        Map<String, Object> detail = bountyService.detail(bountyId, me());
        Map<String, Object> result = new HashMap<>(detail);
        CraftBounty b = (CraftBounty) detail.get("bounty");
        Map<String, Object> view = card(b);
        view.put("requirement", b.getRequirement());
        view.put("finishedSize", b.getFinishedSize());
        view.put("serviceRate", b.getServiceRate());
        view.put("takerNickname", b.getTakerNickname());
        view.put("takerAvatar", b.getTakerAvatar());
        view.put("startedTime", b.getStartedTime());
        view.put("materialDeposited", b.getMaterialDeposited());
        view.put("materialPicked", b.getMaterialPicked());
        view.put("depositTime", b.getDepositTime());
        view.put("cancelRequestBy", b.getCancelRequestBy());
        view.put("extendDeadline", b.getExtendDeadline());
        view.put("rejectReason", b.getRejectReason());
        view.put("closeReason", b.getCloseReason());
        view.put("takerPoints", b.getTakerPoints());
        view.put("refundPoints", b.getRefundPoints());
        view.put("finishTime", b.getFinishTime());
        result.put("bounty", view);
        // 验收阶段的提示要显示「寄存几天后自动确认」
        result.put("autoConfirmDays", ruleService.getInt("craft.bounty.autoConfirmDays"));
        @SuppressWarnings("unchecked")
        List<CraftBountyApply> applies = (List<CraftBountyApply>) detail.get("applies");
        if (applies != null)
        {
            result.put("applies", applies.stream().map(a -> {
                Map<String, Object> item = new HashMap<>();
                item.put("memberId", a.getMemberId());
                item.put("nickname", a.getMemberNickname() == null || a.getMemberNickname().isEmpty() ? "微信用户" : a.getMemberNickname());
                item.put("avatar", a.getMemberAvatar());
                item.put("title", a.getMemberTitle());
                item.put("titleColor", a.getMemberTitleColor());
                item.put("creditScore", a.getCreditScore());
                item.put("doneCount", a.getDoneCount());
                item.put("note", a.getNote());
                item.put("status", a.getStatus());
                item.put("time", a.getCreateTime());
                return item;
            }).toList());
        }
        return success(result);
    }

    @RateLimiter(key = "app_bounty_publish:", time = 60, count = 5, limitType = LimitType.IP)
    @PostMapping
    public AjaxResult publish(@RequestBody Map<String, String> body)
    {
        return success(Map.of("id", bountyService.publish(me(), parseDraft(body)).getBountyId()));
    }

    /** 驳回后修改并重新提交审核 */
    @RateLimiter(key = "app_bounty_publish:", time = 60, count = 5, limitType = LimitType.IP)
    @PostMapping("/{id}/resubmit")
    public AjaxResult resubmit(@PathVariable Long id, @RequestBody Map<String, String> body)
    {
        return success(Map.of("id", bountyService.resubmit(me(), id, parseDraft(body)).getBountyId()));
    }

    /** 制作超期超过宽限期：发布人一键收回解约退分 */
    @PostMapping("/{id}/reclaim")
    public AjaxResult reclaim(@PathVariable Long id) { bountyService.reclaimOverdue(me(), id); return success(); }

    /** 悬赏双方站内留言板（仅发布人/接单人） */
    @RateLimiter(key = "app_bounty_comment:", time = 60, count = 20, limitType = LimitType.IP)
    @PostMapping("/{id}/comment")
    public AjaxResult comment(@PathVariable Long id, @RequestBody Map<String, String> body)
    {
        bountyService.addComment(me(), id, body == null ? null : body.get("content"), body == null ? null : body.get("images"));
        return success();
    }

    private CraftBounty parseDraft(Map<String, String> body)
    {
        if (body == null || !"true".equals(body.get("agreed"))) throw new ServiceException("请先阅读并同意《悬赏规则》");
        CraftBounty draft = new CraftBounty();
        draft.setTitle(body.get("title"));
        draft.setRequirement(body.get("requirement"));
        draft.setImages(body.get("images"));
        draft.setDifficulty(body.get("difficulty"));
        draft.setBeadSize(body.get("beadSize"));
        draft.setFinishedSize(body.get("finishedSize"));
        draft.setProductForm(body.get("productForm"));
        draft.setReward(parseInt(body.get("reward")));
        draft.setDeadline(parseDate(body.get("deadline")));
        draft.setMaterialMode(body.get("materialMode"));
        draft.setTakeMode(body.get("takeMode"));
        return draft;
    }

    @PostMapping("/{id}/cancel") public AjaxResult cancel(@PathVariable Long id) { bountyService.cancel(me(), id); return success(); }
    @PostMapping("/{id}/apply") public AjaxResult apply(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) { bountyService.apply(me(), id, body == null ? null : body.get("note")); return success(); }
    @PostMapping("/{id}/withdraw-apply") public AjaxResult withdrawApply(@PathVariable Long id) { bountyService.withdrawApply(me(), id); return success(); }
    @PostMapping("/{id}/select") public AjaxResult select(@PathVariable Long id, @RequestBody Map<String, Long> body) { bountyService.select(me(), id, body.get("memberId")); return success(); }
    @PostMapping("/{id}/start") public AjaxResult start(@PathVariable Long id) { bountyService.start(me(), id); return success(); }
    @PostMapping("/{id}/abandon") public AjaxResult abandon(@PathVariable Long id) { bountyService.abandon(me(), id); return success(); }
    @PostMapping("/{id}/request-cancel") public AjaxResult requestCancel(@PathVariable Long id) { bountyService.requestCancel(me(), id); return success(); }
    @PostMapping("/{id}/accept") public AjaxResult accept(@PathVariable Long id) { bountyService.accept(me(), id); return success(); }
    @PostMapping("/{id}/agree-extend") public AjaxResult agreeExtend(@PathVariable Long id) { bountyService.agreeExtend(me(), id); return success(); }

    @PostMapping("/{id}/extend")
    public AjaxResult extend(@PathVariable Long id, @RequestBody Map<String, String> body) { bountyService.requestExtend(me(), id, parseDate(body.get("deadline"))); return success(); }

    @PostMapping("/{id}/progress")
    public AjaxResult progress(@PathVariable Long id, @RequestBody Map<String, String> body)
    {
        bountyService.addProgress(me(), id, body.get("images"), parseInt(body.get("percent")), body.get("note"));
        return success();
    }

    @PostMapping("/{id}/appeal")
    public AjaxResult appeal(@PathVariable Long id, @RequestBody Map<String, String> body) { bountyService.appeal(me(), id, body.get("type"), body.get("content"), body.get("images")); return success(); }

    @PostMapping("/{id}/evidence")
    public AjaxResult evidence(@PathVariable Long id, @RequestBody Map<String, String> body) { bountyService.addEvidence(me(), id, body.get("content"), body.get("images")); return success(); }

    @PostMapping("/{id}/review")
    public AjaxResult review(@PathVariable Long id, @RequestBody Map<String, String> body)
    {
        Integer stars = parseInt(body.get("stars"));
        bountyService.review(me(), id, stars == null ? 0 : stars, body.get("tags"));
        return success();
    }

    /** 排行榜：board = TAKER / PUBLISHER，periodType = MONTH / QUARTER / ALL；同时返回我的排名 */
    @GetMapping("/rank")
    public AjaxResult rank(@RequestParam String board, @RequestParam String periodType)
    {
        Map<String, Object> result = new HashMap<>();
        result.put("list", honorService.liveRank(board, periodType, 50).stream().map(this::rankItem).toList());
        CraftRankEntry mine = honorService.myRank(board, periodType, me());
        result.put("mine", mine == null ? null : rankItem(mine));
        return success(result);
    }

    /** 我的称号：已获得称号、佩戴、下一等级进度 */
    @GetMapping("/titles")
    public AjaxResult titles() { return success(honorService.titleCenter(me())); }

    /** 佩戴称号，id 为空表示恢复默认 */
    @PostMapping("/titles/wear")
    public AjaxResult wear(@RequestBody(required = false) Map<String, Long> body) { honorService.wear(me(), body == null ? null : body.get("id")); return success(); }

    private Long me() { return AppMemberContextHolder.getMemberId(); }

    /** 大厅卡片：参考图、标题、奖励、难度、截止、发布人头像昵称和称号、申请人数 */
    private Map<String, Object> card(CraftBounty b)
    {
        Map<String, Object> item = new HashMap<>();
        item.put("id", b.getBountyId());
        item.put("bountyNo", b.getBountyNo());
        item.put("title", b.getTitle());
        item.put("images", b.getImages() == null || b.getImages().isEmpty() ? List.of() : List.of(b.getImages().split(",")));
        item.put("reward", b.getReward());
        item.put("difficulty", b.getDifficulty());
        item.put("beadSize", b.getBeadSize());
        item.put("productForm", b.getProductForm());
        item.put("deadline", b.getDeadline());
        item.put("materialMode", b.getMaterialMode());
        item.put("takeMode", b.getTakeMode());
        item.put("status", b.getStatus());
        item.put("publisherId", b.getPublisherId());
        item.put("publisherNickname", b.getPublisherNickname() == null || b.getPublisherNickname().isEmpty() ? "微信用户" : b.getPublisherNickname());
        item.put("publisherAvatar", b.getPublisherAvatar());
        item.put("publisherTitle", b.getPublisherTitle());
        item.put("publisherTitleColor", b.getPublisherTitleColor());
        item.put("takerId", b.getTakerId());
        item.put("applyCount", b.getApplyCount());
        item.put("createTime", b.getCreateTime());
        return item;
    }

    private Map<String, Object> rankItem(CraftRankEntry e)
    {
        Map<String, Object> item = new HashMap<>();
        item.put("rank", e.getRankNo());
        item.put("memberId", e.getMemberId());
        item.put("nickname", e.getNickname() == null || e.getNickname().isEmpty() ? "微信用户" : e.getNickname());
        item.put("avatar", e.getAvatar());
        item.put("title", e.getTitleName());
        item.put("titleColor", e.getTitleColor());
        item.put("exp", e.getExpValue());
        item.put("doneCount", e.getDoneCount());
        return item;
    }

    private static Integer parseInt(String value)
    {
        try { return value == null || value.isBlank() ? null : Integer.valueOf(value.trim()); }
        catch (NumberFormatException e) { throw new ServiceException("数字格式不正确"); }
    }

    private static Date parseDate(String value)
    {
        Date date = value == null || value.isBlank() ? null : DateUtils.parseDate(value.trim());
        if (value != null && !value.isBlank() && date == null) throw new ServiceException("时间格式不正确");
        return date;
    }
}
