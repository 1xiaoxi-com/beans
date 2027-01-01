package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.system.domain.CraftBounty;
import com.ruoyi.system.domain.CraftBountyAppeal;
import com.ruoyi.system.domain.CraftBountyApply;
import com.ruoyi.system.domain.CraftBountyComment;
import com.ruoyi.system.domain.CraftBountyDeposit;
import com.ruoyi.system.domain.CraftBountyEvidence;
import com.ruoyi.system.domain.CraftBountyProgress;
import com.ruoyi.system.domain.CraftBountyReview;
import com.ruoyi.system.domain.CraftMember;
import com.ruoyi.system.domain.CraftMessage;
import com.ruoyi.system.mapper.CraftBountyMapper;
import com.ruoyi.system.mapper.CraftMemberMapper;
import com.ruoyi.system.service.ICraftBountyService;
import com.ruoyi.system.service.ICraftContentSecurity;
import com.ruoyi.system.service.ICraftHonorService;
import com.ruoyi.system.service.ICraftMessageService;
import com.ruoyi.system.service.ICraftPointsService;
import com.ruoyi.system.service.ICraftRuleService;

@Service
public class CraftBountyServiceImpl implements ICraftBountyService
{
    private static final String PUBLISHER = "PUBLISHER";
    private static final String TAKER = "TAKER";
    private static final Set<String> DIFFICULTIES = Set.of("EASY", "MEDIUM", "HARD");
    private static final Set<String> APPEAL_TYPES = Set.of("MISMATCH", "OVERDUE", "MATERIAL", "OTHER");
    private static final Set<String> RESULTS = Set.of("CONTINUE", "EXTEND", "REFUND", "PAY", "SPLIT");
    private static final Set<String> FAULTS = Set.of("NONE", PUBLISHER, TAKER);
    private static final int MAX_IMAGES = 9;

    /** 联系方式和外部交易信息直接拒绝（PRD 7.7.2 第 3 条）：手机号、微信号、QQ、外部交易用词 */
    private static final Pattern CONTACT = Pattern.compile(
            "1[3-9]\\d{9}|1[3-9]\\d[\\s-]?\\d{4}[\\s-]?\\d{4}|(微信|vx|v信|wx|weixin|加v|薇信|威信|qq|扣扣|企鹅)[号:：\\s]*[a-zA-Z0-9_-]{5,}|淘宝|闲鱼|拼多多|转账|红包|私聊",
            Pattern.CASE_INSENSITIVE);

    @Autowired
    private CraftBountyMapper bountyMapper;

    @Autowired
    private CraftMemberMapper memberMapper;

    @Autowired
    private ICraftPointsService pointsService;

    @Autowired
    private ICraftHonorService honorService;

    @Autowired
    private ICraftRuleService ruleService;

    @Autowired
    private ICraftMessageService messageService;

    @Autowired
    private ICraftContentSecurity contentSecurity;

    /** 通过代理调用自身，定时任务里每个悬赏单独一个事务 */
    @Lazy
    @Autowired
    private ICraftBountyService self;

    // ================= 会员端 =================

    @Override
    @Transactional
    public CraftBounty publish(Long memberId, CraftBounty draft)
    {
        CraftMember member = requireActiveMember(memberId, "发布悬赏");
        honorService.assertNotBanned(memberId);
        if (bountyMapper.countPublishing(memberId) >= ruleService.getInt("craft.bounty.maxPublishing"))
        {
            throw new ServiceException("同时进行中的发布不能超过 " + ruleService.getInt("craft.bounty.maxPublishing") + " 个");
        }
        CraftBounty b = new CraftBounty();
        Date now = new Date();
        fillDraft(b, draft, member, now);
        b.setPublisherId(memberId);
        b.setBountyNo(newBountyNo());
        b.setCreateTime(now);
        b.setStatus(CraftBounty.REVIEWING);

        bountyMapper.insertBounty(b);
        // 冻结奖励积分（PRD 7.7.2 第 2 条），可用积分不足时失败并回滚
        pointsService.changeWithFrozen(memberId, ICraftPointsService.BIZ_BOUNTY_FREEZE, b.getBountyNo(), -b.getReward(), b.getReward(),
                "发布悬赏冻结 · " + b.getTitle(), "", null);
        notifyBounty(memberId, b, "悬赏已提交", "已冻结 " + b.getReward() + " 积分，门店审核通过后在大厅展示");
        return bountyMapper.selectBountyById(b.getBountyId());
    }

    @Override
    @Transactional
    public CraftBounty resubmit(Long memberId, Long bountyId, CraftBounty draft)
    {
        CraftMember member = requireActiveMember(memberId, "发布悬赏");
        honorService.assertNotBanned(memberId);
        CraftBounty b = lockAs(bountyId, memberId, PUBLISHER);
        if (!CraftBounty.REJECTED.equals(b.getStatus())) throw new ServiceException("只有审核未通过的悬赏可以修改重提");
        if (bountyMapper.countPublishing(memberId) >= ruleService.getInt("craft.bounty.maxPublishing"))
        {
            throw new ServiceException("同时进行中的发布不能超过 " + ruleService.getInt("craft.bounty.maxPublishing") + " 个");
        }
        Date now = new Date();
        fillDraft(b, draft, member, now);
        // 重新生成悬赏单号：避免复用旧单号命中积分流水幂等键而跳过冻结积分
        b.setBountyNo(newBountyNo());
        b.setUpdateTime(now);
        if (bountyMapper.resubmitBounty(b) != 1) throw new ServiceException("悬赏状态已变化，请刷新重试");
        pointsService.changeWithFrozen(memberId, ICraftPointsService.BIZ_BOUNTY_FREEZE, b.getBountyNo(), -b.getReward(), b.getReward(),
                "重提悬赏冻结 · " + b.getTitle(), "", null);
        notifyBounty(memberId, b, "悬赏已重新提交", "已冻结 " + b.getReward() + " 积分，门店审核通过后在大厅展示");
        return bountyMapper.selectBountyById(b.getBountyId());
    }

    @Override
    @Transactional
    public void reclaimOverdue(Long memberId, Long bountyId)
    {
        CraftBounty b = lockAs(bountyId, memberId, PUBLISHER);
        if (!CraftBounty.MAKING.equals(b.getStatus())) throw new ServiceException("只有制作中的悬赏可以超期收回");
        if (CraftBounty.MATERIAL_PUBLISHER.equals(b.getMaterialMode()) && Boolean.TRUE.equals(b.getMaterialPicked()))
        {
            throw new ServiceException("接单人已领取您寄存的材料，不能直接收回结单，请发起申诉由门店介入处理材料归还与积分退回");
        }
        int hours = overdueReclaimHours();
        long unlockAt = b.getDeadline().getTime() + hours * 3_600_000L;
        if (System.currentTimeMillis() < unlockAt)
        {
            throw new ServiceException("超过截止时间 " + hours + " 小时后才可一键收回");
        }
        if (b.getTakerId() != null) honorService.penalize(b.getTakerId(), "制作超期未交付被发布人收回", bountyId, "");
        close(b, CraftBounty.CANCELLED, "制作超期 " + hours + " 小时未交付，发布人一键收回", "");
    }

    @Override
    @Transactional
    public void addComment(Long memberId, Long bountyId, String content, String images)
    {
        CraftMember member = memberMapper.selectMemberById(memberId);
        if (member == null || CraftMember.STATUS_DISABLED.equals(member.getStatus())) throw new ServiceException("会员不存在或已停用");
        CraftBounty b = lockParty(bountyId, memberId);
        if (b.getTakerId() == null || !Set.of(CraftBounty.MAKING, CraftBounty.ACCEPTING, CraftBounty.APPEALING).contains(b.getStatus()))
        {
            throw new ServiceException("仅选定接单人后至结单前可以互相留言");
        }
        String body = text(content, "留言内容", 500, true);
        if (CONTACT.matcher(body).find()) throw new ServiceException("留言不能包含手机号、微信号等联系方式或外部交易信息");
        String checked = contentSecurity.checkText(member.getOpenid(), body);
        if (checked != null && checked.startsWith("风险")) throw new ServiceException("留言内容未通过安全检测，请修改后发送");
        String photos = images(images, false);
        if (!photos.isEmpty() && photos.split(",").length > 3) throw new ServiceException("留言图片最多 3 张");

        String role = memberId.equals(b.getPublisherId()) ? PUBLISHER : TAKER;
        CraftBountyComment c = new CraftBountyComment();
        c.setBountyId(bountyId);
        c.setMemberId(memberId);
        c.setRole(role);
        c.setContent(body);
        c.setImages(photos);
        c.setCreateTime(new Date());
        bountyMapper.insertComment(c);

        Long otherId = PUBLISHER.equals(role) ? b.getTakerId() : b.getPublisherId();
        String senderRole = PUBLISHER.equals(role) ? "发布人" : "接单人";
        notifyBounty(otherId, b, "悬赏收到新留言", senderRole + "：" + (body.length() > 60 ? body.substring(0, 60) + "…" : body));
    }

    private void fillDraft(CraftBounty b, CraftBounty draft, CraftMember member, Date now)
    {
        b.setTitle(text(draft.getTitle(), "标题", 50, true));
        b.setRequirement(text(draft.getRequirement(), "制作要求", 1000, true));
        b.setImages(images(draft.getImages(), true));
        if (!in(DIFFICULTIES, draft.getDifficulty())) throw new ServiceException("请选择难度");
        b.setDifficulty(draft.getDifficulty());
        b.setBeadSize(text(draft.getBeadSize(), "豆子规格", 20, true));
        b.setFinishedSize(text(draft.getFinishedSize(), "成品尺寸", 50, false));
        b.setProductForm(text(draft.getProductForm(), "成品形式", 20, true));
        int min = ruleService.getInt("craft.bounty.minReward");
        if (draft.getReward() == null || draft.getReward() < min) throw new ServiceException("奖励积分不能低于 " + min);
        b.setReward(draft.getReward());
        if (draft.getDeadline() == null || draft.getDeadline().getTime() < now.getTime() + 86_400_000L) throw new ServiceException("截止时间至少在 24 小时之后");
        b.setDeadline(draft.getDeadline());
        b.setMaterialMode(CraftBounty.MATERIAL_PUBLISHER.equals(draft.getMaterialMode()) ? CraftBounty.MATERIAL_PUBLISHER : CraftBounty.MATERIAL_SELF);
        b.setTakeMode(CraftBounty.TAKE_FIRST.equals(draft.getTakeMode()) ? CraftBounty.TAKE_FIRST : CraftBounty.TAKE_SELECT);
        b.setServiceRate(ruleService.getDecimal("craft.bounty.serviceRate"));
        // 含联系方式、外部交易信息的直接拒绝；其余交给微信内容安全检测，结果供门店审核参考
        String content = b.getTitle() + "\n" + b.getRequirement() + "\n" + b.getFinishedSize() + "\n" + b.getProductForm();
        if (CONTACT.matcher(content).find()) throw new ServiceException("内容不能包含手机号、微信号等联系方式或外部交易信息");
        b.setSecurityResult(contentSecurity.checkText(member.getOpenid(), content));
    }

    private int overdueReclaimHours()
    {
        String val = ruleService.getOptional("craft.bounty.overdueReclaimHours");
        try { return val.isEmpty() ? 24 : Math.max(1, Integer.parseInt(val)); }
        catch (NumberFormatException e) { return 24; }
    }

    @Override
    public List<CraftBounty> hall(CraftBounty query, String sort, Integer minReward, Integer maxReward)
    {
        return bountyMapper.selectHall(query == null ? new CraftBounty() : query, sort, minReward, maxReward, new Date());
    }

    @Override
    public List<CraftBounty> mine(Long memberId, String role, String status)
    {
        return bountyMapper.selectMine(memberId, TAKER.equals(role) ? TAKER : PUBLISHER, status);
    }

    @Override
    public Map<String, Object> detail(Long bountyId, Long viewerId)
    {
        CraftBounty b = bountyMapper.selectBountyById(bountyId);
        if (b == null) throw new ServiceException("悬赏不存在");
        boolean isPublisher = viewerId != null && viewerId.equals(b.getPublisherId());
        boolean isTaker = viewerId != null && viewerId.equals(b.getTakerId());
        // 会员只能看到大厅中的悬赏，或者自己参与的悬赏
        if (viewerId != null && !isPublisher && !isTaker && !CraftBounty.OPEN.equals(b.getStatus()) && bountyMapper.selectApply(bountyId, viewerId) == null)
        {
            throw new ServiceException("悬赏不存在或已下架");
        }
        Map<String, Object> result = new HashMap<>();
        result.put("bounty", b);
        result.put("role", isPublisher ? PUBLISHER : isTaker ? TAKER : "VIEWER");
        CraftBountyApply myApply = viewerId == null ? null : bountyMapper.selectApply(bountyId, viewerId);
        result.put("myApply", myApply);
        // 申请列表只给发布人和门店看；进度、寄存、申诉只给双方和门店看（PRD 7.7.4 发布人可以查看进度）
        if (viewerId == null || isPublisher) result.put("applies", bountyMapper.selectApplies(bountyId));
        if (viewerId == null || isPublisher || isTaker)
        {
            result.put("progress", bountyMapper.selectProgress(bountyId));
            result.put("deposits", bountyMapper.selectDeposits(bountyId));
            result.put("appeals", bountyMapper.selectAppealsByBounty(bountyId));
            result.put("reviews", bountyMapper.selectReviews(bountyId));
            result.put("comments", bountyMapper.selectComments(bountyId));
        }
        int reclaimHours = overdueReclaimHours();
        result.put("overdueReclaimHours", reclaimHours);
        boolean canReclaim = isPublisher && CraftBounty.MAKING.equals(b.getStatus()) && b.getDeadline() != null
                && System.currentTimeMillis() >= b.getDeadline().getTime() + reclaimHours * 3_600_000L;
        result.put("canReclaim", canReclaim);
        return result;
    }

    @Override
    @Transactional
    public void cancel(Long memberId, Long bountyId)
    {
        CraftBounty b = lockAs(bountyId, memberId, PUBLISHER);
        // 待审核、待接单可直接取消（PRD 7.7.7）；已选定接单人走协商取消
        if (!CraftBounty.REVIEWING.equals(b.getStatus()) && !CraftBounty.OPEN.equals(b.getStatus()))
        {
            throw new ServiceException(CraftBounty.MAKING.equals(b.getStatus()) && b.getStartedTime() == null ? "已选定接单人，需双方协商取消" : "当前状态不能取消");
        }
        close(b, CraftBounty.CANCELLED, "发布人取消", "");
    }

    @Override
    @Transactional
    public void apply(Long memberId, Long bountyId, String note)
    {
        requireActiveMember(memberId, "接取悬赏");
        honorService.assertNotBanned(memberId);
        CraftBounty b = bountyMapper.selectBountyForUpdate(bountyId);
        if (b == null || !CraftBounty.OPEN.equals(b.getStatus()) || !b.getDeadline().after(new Date())) throw new ServiceException("该悬赏已不接受申请");
        assertDifferentPerson(b.getPublisherId(), memberId);
        String value = text(note, "申请说明", 100, false);
        if (!value.isEmpty() && CONTACT.matcher(value).find()) throw new ServiceException("申请说明不能包含联系方式");
        CraftBountyApply existing = bountyMapper.selectApply(bountyId, memberId);
        if (existing != null && !CraftBountyApply.WITHDRAWN.equals(existing.getStatus())) throw new ServiceException("你已申请过该悬赏");
        boolean first = CraftBounty.TAKE_FIRST.equals(b.getTakeMode());
        if (first) assertTakingLimit(memberId);
        if (existing != null)
        {
            bountyMapper.updateApplyStatus(existing.getApplyId(), CraftBountyApply.WITHDRAWN, first ? CraftBountyApply.SELECTED : CraftBountyApply.APPLIED);
        }
        else
        {
            CraftBountyApply apply = new CraftBountyApply();
            apply.setBountyId(bountyId);
            apply.setMemberId(memberId);
            apply.setNote(value);
            apply.setStatus(first ? CraftBountyApply.SELECTED : CraftBountyApply.APPLIED);
            apply.setCreateTime(new Date());
            try { bountyMapper.insertApply(apply); }
            catch (DuplicateKeyException e) { throw new ServiceException("你已申请过该悬赏"); }
        }
        // 先到先得：第一个申请的直接成为接单人；悬赏行锁 + 状态条件保证并发只有一个成功
        if (first) lockTaker(b, memberId);
    }

    @Override
    @Transactional
    public void withdrawApply(Long memberId, Long bountyId)
    {
        bountyMapper.selectBountyForUpdate(bountyId);
        CraftBountyApply apply = bountyMapper.selectApply(bountyId, memberId);
        if (apply == null || bountyMapper.updateApplyStatus(apply.getApplyId(), CraftBountyApply.APPLIED, CraftBountyApply.WITHDRAWN) != 1)
        {
            throw new ServiceException("没有可撤回的申请");
        }
    }

    @Override
    @Transactional
    public void select(Long memberId, Long bountyId, Long takerId)
    {
        CraftBounty b = lockAs(bountyId, memberId, PUBLISHER);
        if (!CraftBounty.OPEN.equals(b.getStatus())) throw new ServiceException("该悬赏当前不能选定接单人");
        if (b.getDeadline() != null && !b.getDeadline().after(new Date())) throw new ServiceException("该悬赏已过截止时间，不能再选定接单人");
        CraftBountyApply apply = takerId == null ? null : bountyMapper.selectApply(bountyId, takerId);
        if (apply == null || !CraftBountyApply.APPLIED.equals(apply.getStatus())) throw new ServiceException("该会员没有申请或已撤回申请");
        assertDifferentPerson(b.getPublisherId(), takerId);
        honorService.assertNotBanned(takerId);
        assertTakingLimit(takerId);
        bountyMapper.updateApplyStatus(apply.getApplyId(), CraftBountyApply.APPLIED, CraftBountyApply.SELECTED);
        lockTaker(b, takerId);
    }

    @Override
    @Transactional
    public void start(Long memberId, Long bountyId)
    {
        CraftBounty b = lockAs(bountyId, memberId, TAKER);
        if (!CraftBounty.MAKING.equals(b.getStatus()) || b.getStartedTime() != null) throw new ServiceException("当前不能开始制作");
        if (CraftBounty.MATERIAL_PUBLISHER.equals(b.getMaterialMode()) && !Boolean.TRUE.equals(b.getMaterialPicked())) throw new ServiceException("请先到店领取发布人寄存的材料");
        b.setStartedTime(new Date());
        b.setCancelRequestBy(null);
        save(b);
    }

    @Override
    @Transactional
    public void abandon(Long memberId, Long bountyId)
    {
        CraftBounty b = lockAs(bountyId, memberId, TAKER);
        if (!CraftBounty.MAKING.equals(b.getStatus())) throw new ServiceException("当前不能放弃");
        if (CraftBounty.MATERIAL_PUBLISHER.equals(b.getMaterialMode()) && Boolean.TRUE.equals(b.getMaterialPicked()))
        {
            throw new ServiceException("已领取发布人寄存的材料，不能直接放弃，请发起申诉并联系门店处理材料归还");
        }
        Date now = new Date();
        boolean started = b.getStartedTime() != null;
        boolean overdue = b.getDeadline() != null && !b.getDeadline().after(now);
        CraftBountyApply apply = bountyMapper.selectApply(bountyId, memberId);
        if (apply != null) bountyMapper.updateApplyStatus(apply.getApplyId(), CraftBountyApply.SELECTED, CraftBountyApply.ABANDONED);
        // 开始制作后放弃，或拖过截止时间仍未制作而放弃，均计违约（PRD 7.7.3 第 5 条）
        if (started || overdue)
        {
            honorService.penalize(memberId, started ? "开始制作后放弃悬赏" : "超过截止时间未制作并放弃悬赏", bountyId, "");
        }
        // 已过截止时间时不再放回无效大厅，直接按过期退回发布人积分
        if (overdue)
        {
            close(b, CraftBounty.EXPIRED, "接单人超期后放弃，悬赏已过期退回积分", "");
            return;
        }
        // 悬赏回到待接单，未选中的申请人可被重新选择
        bountyMapper.resetApplies(bountyId);
        b.setTakerId(null);
        b.setTakenTime(null);
        b.setStartedTime(null);
        b.setCancelRequestBy(null);
        b.setExtendDeadline(null);
        b.setMaterialPicked(false);
        b.setStatus(CraftBounty.OPEN);
        save(b);
        notifyBounty(b.getPublisherId(), b, "接单人已放弃", "悬赏重新回到待接单，可以重新选择接单人");
    }

    @Override
    @Transactional
    public void requestCancel(Long memberId, Long bountyId)
    {
        CraftBounty b = lockParty(bountyId, memberId);
        if (!CraftBounty.MAKING.equals(b.getStatus()) || b.getStartedTime() != null) throw new ServiceException("只有选定接单人、尚未开始制作时可以协商取消");
        String role = memberId.equals(b.getPublisherId()) ? PUBLISHER : TAKER;
        if (b.getCancelRequestBy() == null || b.getCancelRequestBy().equals(role))
        {
            b.setCancelRequestBy(role);
            save(b);
            return;
        }
        // 另一方同意：取消并退回积分
        close(b, CraftBounty.CANCELLED, "双方协商取消", "");
    }

    @Override
    @Transactional
    public void addProgress(Long memberId, Long bountyId, String images, Integer percent, String note)
    {
        CraftBounty b = lockAs(bountyId, memberId, TAKER);
        if (!CraftBounty.MAKING.equals(b.getStatus())) throw new ServiceException("当前不能提交进度");
        if (b.getStartedTime() == null) throw new ServiceException("请先点击「开始制作」");
        if (percent == null || percent < 0 || percent > 100) throw new ServiceException("完成比例必须在 0 到 100 之间");
        String value = text(note, "说明", 200, false);
        if (!value.isEmpty() && CONTACT.matcher(value).find()) throw new ServiceException("说明不能包含联系方式");
        CraftBountyProgress p = new CraftBountyProgress();
        p.setBountyId(bountyId);
        p.setMemberId(memberId);
        p.setImages(images(images, false));
        p.setPercent(percent);
        p.setNote(value);
        p.setCreateTime(new Date());
        bountyMapper.insertProgress(p);
    }

    @Override
    @Transactional
    public void requestExtend(Long memberId, Long bountyId, Date newDeadline)
    {
        CraftBounty b = lockAs(bountyId, memberId, PUBLISHER);
        if (!CraftBounty.MAKING.equals(b.getStatus())) throw new ServiceException("当前不能延期");
        if (newDeadline == null || !newDeadline.after(b.getDeadline()) || !newDeadline.after(new Date())) throw new ServiceException("新的截止时间必须晚于原截止时间和当前时间");
        b.setExtendDeadline(newDeadline);
        save(b);
    }

    @Override
    @Transactional
    public void agreeExtend(Long memberId, Long bountyId)
    {
        CraftBounty b = lockAs(bountyId, memberId, TAKER);
        if (!CraftBounty.MAKING.equals(b.getStatus()) || b.getExtendDeadline() == null) throw new ServiceException("没有待确认的延期");
        b.setDeadline(b.getExtendDeadline());
        b.setExtendDeadline(null);
        save(b);
    }

    @Override
    @Transactional
    public void accept(Long memberId, Long bountyId)
    {
        CraftBounty b = lockAs(bountyId, memberId, PUBLISHER);
        if (!CraftBounty.ACCEPTING.equals(b.getStatus())) throw new ServiceException("成品寄存到店后才能验收");
        finish(b, b.getReward(), "ACCEPT", "");
    }

    @Override
    @Transactional
    public void appeal(Long memberId, Long bountyId, String type, String content, String images)
    {
        CraftBounty b = lockParty(bountyId, memberId);
        // 制作中、待验收可以申诉（PRD 7.7.7）
        if (!CraftBounty.MAKING.equals(b.getStatus()) && !CraftBounty.ACCEPTING.equals(b.getStatus())) throw new ServiceException("当前状态不能申诉");
        if (!in(APPEAL_TYPES, type)) throw new ServiceException("请选择申诉类型");
        String role = memberId.equals(b.getPublisherId()) ? PUBLISHER : TAKER;
        openAppeal(b, memberId, role, type, text(content, "申诉说明", 500, true), images(images, false));
    }

    @Override
    @Transactional
    public void addEvidence(Long memberId, Long bountyId, String content, String images)
    {
        CraftBounty b = lockParty(bountyId, memberId);
        CraftBountyAppeal appeal = bountyMapper.selectOpenAppeal(bountyId);
        if (appeal == null || !CraftBounty.APPEALING.equals(b.getStatus())) throw new ServiceException("没有进行中的申诉");
        insertEvidence(appeal.getAppealId(), memberId, memberId.equals(b.getPublisherId()) ? PUBLISHER : TAKER, text(content, "陈述", 500, true), images(images, false));
    }

    @Override
    @Transactional
    public void review(Long memberId, Long bountyId, int stars, String tags)
    {
        CraftBounty b = lockParty(bountyId, memberId);
        if (!CraftBounty.DONE.equals(b.getStatus())) throw new ServiceException("悬赏完成后才能评价");
        if (stars < 1 || stars > 5) throw new ServiceException("请选择 1 到 5 星");
        boolean isPublisher = memberId.equals(b.getPublisherId());
        CraftBountyReview r = new CraftBountyReview();
        r.setBountyId(bountyId);
        r.setReviewerId(memberId);
        r.setRevieweeId(isPublisher ? b.getTakerId() : b.getPublisherId());
        r.setReviewerRole(isPublisher ? PUBLISHER : TAKER);
        r.setStars(stars);
        r.setTags(text(tags, "标签", 200, false));
        r.setCreateTime(new Date());
        try { bountyMapper.insertReview(r); }
        catch (DuplicateKeyException e) { throw new ServiceException("你已经评价过了"); }
        // 发布人对接单人的评分影响接单人信用分（PRD 7.7.6）
        if (isPublisher) honorService.rateTaker(b.getTakerId(), stars, bountyId);
    }

    // ================= 门店端 =================

    @Override public List<CraftBounty> selectBountyList(CraftBounty query) { return bountyMapper.selectBountyList(query); }
    @Override public List<CraftBountyAppeal> selectAppealList(CraftBountyAppeal query) { return bountyMapper.selectAppealList(query); }

    @Override
    @Transactional
    public void approve(Long bountyId, String operator)
    {
        CraftBounty b = lock(bountyId);
        if (!CraftBounty.REVIEWING.equals(b.getStatus())) throw new ServiceException("该悬赏不是待审核状态");
        if (!b.getDeadline().after(new Date())) throw new ServiceException("该悬赏已过截止时间，请拒绝");
        b.setStatus(CraftBounty.OPEN);
        b.setReviewBy(operator);
        b.setReviewTime(new Date());
        save(b);
        notifyBounty(b.getPublisherId(), b, "悬赏审核通过", "已在悬赏大厅展示，等待接单");
    }

    @Override
    @Transactional
    public void reject(Long bountyId, String reason, String operator)
    {
        CraftBounty b = lock(bountyId);
        if (!CraftBounty.REVIEWING.equals(b.getStatus())) throw new ServiceException("该悬赏不是待审核状态");
        String value = text(reason, "拒绝原因", 200, true);
        b.setReviewBy(operator);
        b.setReviewTime(new Date());
        b.setRejectReason(value);
        // 审核不通过，冻结积分立即解冻退回（PRD 7.7.2 第 4 条）
        close(b, CraftBounty.REJECTED, value, operator);
    }

    @Override
    @Transactional
    public void forceClose(Long bountyId, String reason, String operator)
    {
        CraftBounty b = lock(bountyId);
        if (Set.of(CraftBounty.DONE, CraftBounty.REJECTED, CraftBounty.CANCELLED, CraftBounty.EXPIRED).contains(b.getStatus())) throw new ServiceException("该悬赏已结束");
        if (CraftBounty.APPEALING.equals(b.getStatus())) throw new ServiceException("申诉中的悬赏请在「申诉处理」中仲裁");
        // 违规悬赏强制关闭，积分退回发布人（PRD 8.6）
        close(b, CraftBounty.CANCELLED, "门店强制关闭：" + text(reason, "关闭原因", 180, true), operator);
    }

    @Override
    @Transactional
    public void deposit(Long bountyId, String kind, Long memberId, String images, String remark, String operator)
    {
        CraftBounty b = lock(bountyId);
        String note = text(remark, "备注", 200, false);
        String photos = images(images, false);
        switch (kind == null ? "" : kind)
        {
            case "MATERIAL_IN" -> {
                if (!CraftBounty.MATERIAL_PUBLISHER.equals(b.getMaterialMode())) throw new ServiceException("该悬赏由接单人自备材料");
                if (!memberId.equals(b.getPublisherId())) throw new ServiceException("材料应由发布人寄存，请扫发布人的会员码");
                if (!Set.of(CraftBounty.OPEN, CraftBounty.MAKING).contains(b.getStatus())) throw new ServiceException("当前状态不能寄存材料");
                if (Boolean.TRUE.equals(b.getMaterialDeposited())) throw new ServiceException("材料已寄存");
                b.setMaterialDeposited(true);
            }
            case "MATERIAL_OUT" -> {
                if (!memberId.equals(b.getTakerId())) throw new ServiceException("材料应由接单人领取，请扫接单人的会员码");
                if (!CraftBounty.MAKING.equals(b.getStatus())) throw new ServiceException("当前状态不能领取材料");
                if (!Boolean.TRUE.equals(b.getMaterialDeposited())) throw new ServiceException("发布人还没有寄存材料");
                if (Boolean.TRUE.equals(b.getMaterialPicked())) throw new ServiceException("材料已领取");
                b.setMaterialPicked(true);
            }
            case "PRODUCT_IN" -> {
                if (!memberId.equals(b.getTakerId())) throw new ServiceException("成品应由接单人寄存，请扫接单人的会员码");
                if (!CraftBounty.MAKING.equals(b.getStatus())) throw new ServiceException("该悬赏不在制作中");
                if (photos.isEmpty()) throw new ServiceException("请拍照登记成品");
                b.setStatus(CraftBounty.ACCEPTING);
                b.setDepositTime(new Date());
                b.setExtendDeadline(null);
                b.setCancelRequestBy(null);
                notifyBounty(b.getPublisherId(), b, "成品已寄存", "接单人已把成品寄存到门店，请到店验收或等待自动确认");
                messageService.subscribe(b.getPublisherId(), ICraftMessageService.SCENE_BOUNTY_ACCEPTING, bountyLink(b),
                        Map.of("title", b.getTitle(), "time", timeText(b.getDepositTime()), "tip", "成品已寄存门店，请尽快验收"));
            }
            case "PRODUCT_OUT" -> {
                if (!memberId.equals(b.getPublisherId())) throw new ServiceException("请扫发布人的会员码完成验收");
                if (!CraftBounty.ACCEPTING.equals(b.getStatus())) throw new ServiceException("该悬赏不是待验收状态");
            }
            default -> throw new ServiceException("登记类型无效");
        }
        CraftBountyDeposit d = new CraftBountyDeposit();
        d.setBountyId(bountyId);
        d.setKind(kind);
        d.setMemberId(memberId);
        d.setImages(photos);
        d.setRemark(note);
        d.setOperator(operator);
        d.setCreateTime(new Date());
        bountyMapper.insertDeposit(d);
        // 当面验收通过：确认交付并结算（PRD 7.7.5 第 2 条）
        if ("PRODUCT_OUT".equals(kind)) finish(b, b.getReward(), "ACCEPT", operator);
        else save(b);
    }

    @Override
    @Transactional
    public void rejectOnSite(Long bountyId, Long memberId, String reason, String operator)
    {
        CraftBounty b = lock(bountyId);
        if (!memberId.equals(b.getPublisherId())) throw new ServiceException("请扫发布人的会员码");
        if (!CraftBounty.ACCEPTING.equals(b.getStatus())) throw new ServiceException("该悬赏不是待验收状态");
        openAppeal(b, memberId, PUBLISHER, "MISMATCH", "当面验收不通过：" + text(reason, "不通过原因", 480, true), "");
    }

    @Override
    @Transactional
    public void arbitrate(Long appealId, String result, String faultParty, Integer takerPoints, Date newDeadline, String reason, String operator)
    {
        CraftBountyAppeal appeal = bountyMapper.selectAppealForUpdate(appealId);
        if (appeal == null || !"OPEN".equals(appeal.getStatus())) throw new ServiceException("该申诉不是处理中状态");
        if (!in(RESULTS, result)) throw new ServiceException("请选择仲裁结果");
        String fault = in(FAULTS, faultParty) ? faultParty : "NONE";
        String value = text(reason, "仲裁理由", 500, true);
        CraftBounty b = lock(appeal.getBountyId());
        if (!CraftBounty.APPEALING.equals(b.getStatus())) throw new ServiceException("悬赏状态已变化");
        Integer pointsToTaker = null;
        switch (result)
        {
            case "CONTINUE" -> {
                // 继续履约：回到申诉前的状态；待验收的重新起算自动确认时间
                b.setStatus(appeal.getFromStatus());
                if (CraftBounty.ACCEPTING.equals(b.getStatus())) b.setDepositTime(new Date());
            }
            case "EXTEND" -> {
                if (newDeadline == null || !newDeadline.after(new Date())) throw new ServiceException("请设置晚于当前时间的新截止时间");
                b.setStatus(CraftBounty.MAKING);
                b.setDeadline(newDeadline);
            }
            case "REFUND" -> pointsToTaker = 0;
            case "PAY" -> pointsToTaker = b.getReward();
            case "SPLIT" -> {
                if (takerPoints == null || takerPoints <= 0 || takerPoints >= b.getReward()) throw new ServiceException("按比例分配时，接单人所得必须大于 0 且小于奖励积分");
                pointsToTaker = takerPoints;
            }
            default -> throw new ServiceException("请选择仲裁结果");
        }
        appeal.setResult(result);
        appeal.setFaultParty(fault);
        appeal.setTakerPoints(pointsToTaker);
        appeal.setNewDeadline("EXTEND".equals(result) ? newDeadline : null);
        appeal.setRulingReason(value);
        appeal.setRulingBy(operator);
        appeal.setRulingTime(new Date());
        if (bountyMapper.updateAppealRuling(appeal) != 1) throw new ServiceException("申诉状态已变化");
        // 被判违约的一方扣信用分（PRD 7.7.7）
        if (PUBLISHER.equals(fault)) honorService.penalize(b.getPublisherId(), "悬赏仲裁判定违约", b.getBountyId(), operator);
        if (TAKER.equals(fault) && b.getTakerId() != null) honorService.penalize(b.getTakerId(), "悬赏仲裁判定违约", b.getBountyId(), operator);
        if (pointsToTaker == null)
        {
            save(b);
            notifyBounty(b.getPublisherId(), b, "申诉已仲裁", "结果：" + RULING_TEXT.getOrDefault(result, result));
            notifyBounty(b.getTakerId(), b, "申诉已仲裁", "结果：" + RULING_TEXT.getOrDefault(result, result));
        }
        else if (pointsToTaker == 0) close(b, CraftBounty.CANCELLED, "仲裁全额退回发布人", operator);
        else finish(b, pointsToTaker, "RULING", operator);
    }

    // ================= 定时任务 =================

    @Override
    public int expire(Date now)
    {
        int count = 0;
        for (Long id : bountyMapper.selectExpiredIds(now))
        {
            try { count += self.expireOne(id, now); }
            catch (Exception e) { /* 单个失败不影响其他悬赏，下次任务重试 */ }
        }
        return count;
    }

    @Override
    @Transactional
    public int expireOne(Long bountyId, Date now)
    {
        CraftBounty b = lock(bountyId);
        if (!Set.of(CraftBounty.REVIEWING, CraftBounty.OPEN).contains(b.getStatus()) || b.getDeadline().after(now)) return 0;
        close(b, CraftBounty.EXPIRED, "超过截止时间无人接单", "system");
        return 1;
    }

    @Override
    public int autoConfirm(Date now)
    {
        Date before = new Date(now.getTime() - ruleService.getInt("craft.bounty.autoConfirmDays") * 86_400_000L);
        int count = 0;
        for (Long id : bountyMapper.selectAutoConfirmIds(before))
        {
            try { count += self.autoConfirmOne(id, before); }
            catch (Exception e) { /* 下次任务重试 */ }
        }
        return count;
    }

    @Override
    @Transactional
    public int autoConfirmOne(Long bountyId, Date before)
    {
        CraftBounty b = lock(bountyId);
        // 申诉中的悬赏状态不是待验收，不会被自动确认（PRD 7.7.7）
        if (!CraftBounty.ACCEPTING.equals(b.getStatus()) || b.getDepositTime() == null || b.getDepositTime().after(before)) return 0;
        finish(b, b.getReward(), "AUTO", "system");
        return 1;
    }

    @Override
    public int remindOverdue(Date now)
    {
        int count = 0;
        for (Long id : bountyMapper.selectOverdueRemindIds(now))
        {
            try { count += self.remindOverdueOne(id, now); }
            catch (Exception e) { /* 单个失败不影响其他悬赏，下次任务重试 */ }
        }
        return count;
    }

    @Override
    @Transactional
    public int remindOverdueOne(Long bountyId, Date now)
    {
        CraftBounty b = lock(bountyId);
        // 只提醒制作中、已过截止时间还没寄存的悬赏。每个截止时间只提醒一次：延期后截止时间变了，再超期会再提醒
        if (!CraftBounty.MAKING.equals(b.getStatus()) || b.getDeadline().after(now)) return 0;
        if (bountyMapper.markOverdueReminded(bountyId) != 1) return 0;
        String deadline = timeText(b.getDeadline());
        notifyBounty(b.getTakerId(), b, "制作已超过截止时间", "截止时间 " + deadline + " 已过，成品还没有寄存到店，请尽快完成并送到门店寄存。");
        notifyBounty(b.getPublisherId(), b, "悬赏已超过截止时间", "截止时间 " + deadline + " 已过，接单人还没有把成品寄存到店。你可以在悬赏详情里申请延期，或者发起申诉。");
        Map<String, String> overdueValues = Map.of("title", b.getTitle(), "deadline", deadline, "tip", "悬赏已超过截止时间，请及时处理");
        messageService.subscribe(b.getTakerId(), ICraftMessageService.SCENE_BOUNTY_OVERDUE, bountyLink(b), overdueValues);
        messageService.subscribe(b.getPublisherId(), ICraftMessageService.SCENE_BOUNTY_OVERDUE, bountyLink(b), overdueValues);
        return 1;
    }

    // ================= 内部 =================

    /** 锁定接单人：悬赏进入制作中，其他申请人标为未选中 */
    private void lockTaker(CraftBounty b, Long takerId)
    {
        if (bountyMapper.updateStatus(b.getBountyId(), CraftBounty.OPEN, CraftBounty.MAKING) != 1) throw new ServiceException("该悬赏已被他人接单");
        // 其他申请人收到未选中通知（PRD 7.7.3）
        for (CraftBountyApply apply : bountyMapper.selectApplies(b.getBountyId()))
        {
            if (!takerId.equals(apply.getMemberId()) && CraftBountyApply.APPLIED.equals(apply.getStatus()))
            {
                notifyBounty(apply.getMemberId(), b, "悬赏未选中", "该悬赏已选定其他接单人");
            }
        }
        bountyMapper.updateOtherApplies(b.getBountyId(), takerId, CraftBountyApply.UNSELECTED);
        b.setStatus(CraftBounty.MAKING);
        b.setTakerId(takerId);
        b.setTakenTime(new Date());
        b.setStartedTime(null);
        save(b);

        CraftMember taker = memberMapper.selectMemberById(takerId);
        String name = taker == null || taker.getNickname() == null || taker.getNickname().isEmpty() ? "会员" : taker.getNickname();
        notifyBounty(takerId, b, "接单成功", "请在截止时间 " + timeText(b.getDeadline()) + " 前完成并送到门店");
        notifyBounty(b.getPublisherId(), b, "悬赏已被接单", name + " 已接单，悬赏进入制作中");
        messageService.subscribe(b.getPublisherId(), ICraftMessageService.SCENE_BOUNTY_TAKEN, bountyLink(b),
                Map.of("title", b.getTitle(), "taker", name, "time", timeText(b.getTakenTime())));
    }

    /** 关闭悬赏（拒绝、取消、过期、强制关闭、仲裁退回）：冻结积分全部退回发布人 */
    private void close(CraftBounty b, String status, String reason, String operator)
    {
        pointsService.changeWithFrozen(b.getPublisherId(), ICraftPointsService.BIZ_BOUNTY_UNFREEZE, b.getBountyNo(), b.getReward(), -b.getReward(),
                "悬赏积分退回 · " + b.getTitle(), operator, reason);
        b.setStatus(status);
        b.setRefundPoints(b.getReward());
        b.setTakerPoints(0);
        b.setFeePoints(0);
        b.setCloseReason(reason.length() > 200 ? reason.substring(0, 200) : reason);
        b.setFinishTime(new Date());
        save(b);
        notifyBounty(b.getPublisherId(), b, "悬赏已结束", (reason.isEmpty() ? "" : reason + "，") + "奖励积分 " + b.getReward() + " 已退回");
        if (b.getTakerId() != null) notifyBounty(b.getTakerId(), b, "悬赏已结束", reason);
    }

    /**
     * 结算（PRD 7.7.6）：发布人冻结积分扣除；接单人得到 gross 扣服务费；未分配给接单人的部分退回发布人。
     * 双方按实际结算给接单人的积分计经验值。
     */
    private void finish(CraftBounty b, int gross, String finishType, String operator)
    {
        int reward = b.getReward();
        int fee = BigDecimal.valueOf(gross).multiply(b.getServiceRate()).divide(BigDecimal.valueOf(100), 0, RoundingMode.FLOOR).intValue();
        int toTaker = gross - fee;
        int refund = reward - gross;
        pointsService.changeWithFrozen(b.getPublisherId(), ICraftPointsService.BIZ_BOUNTY_PAY, b.getBountyNo(), refund, -reward,
                "悬赏完成支付 · " + b.getTitle(), operator, refund > 0 ? "退回 " + refund + " 积分" : null);
        if (toTaker > 0)
        {
            pointsService.changeAvailable(b.getTakerId(), ICraftPointsService.BIZ_BOUNTY_INCOME, b.getBountyNo(), toTaker,
                    "完成悬赏 · " + b.getTitle(), operator, fee > 0 ? "服务费 " + fee + " 积分" : null, false);
        }
        Date now = new Date();
        int takerExp = BigDecimal.valueOf(gross).multiply(ruleService.getDecimal("craft.bounty.takerExpRate")).setScale(0, RoundingMode.FLOOR).intValue();
        int publisherExp = BigDecimal.valueOf(gross).multiply(ruleService.getDecimal("craft.bounty.publisherExpRate")).setScale(0, RoundingMode.FLOOR).intValue();
        honorService.addExp(b.getTakerId(), TAKER, b.getBountyId(), takerExp, now);
        honorService.addExp(b.getPublisherId(), PUBLISHER, b.getBountyId(), publisherExp, now);
        b.setStatus(CraftBounty.DONE);
        b.setTakerPoints(toTaker);
        b.setFeePoints(fee);
        b.setRefundPoints(refund);
        b.setFinishType(finishType);
        b.setFinishTime(now);
        save(b);
        notifyBounty(b.getTakerId(), b, "悬赏已完成", "获得 " + toTaker + " 积分" + (fee > 0 ? "（已扣服务费 " + fee + " 积分）" : ""));
        notifyBounty(b.getPublisherId(), b, "悬赏已完成", "接单人获得 " + toTaker + " 积分" + (refund > 0 ? "，退回 " + refund + " 积分" : ""));
        Map<String, String> doneValues = Map.of("title", b.getTitle(), "points", String.valueOf(toTaker), "time", timeText(now), "result", "已完成");
        messageService.subscribe(b.getTakerId(), ICraftMessageService.SCENE_BOUNTY_DONE, bountyLink(b), doneValues);
        messageService.subscribe(b.getPublisherId(), ICraftMessageService.SCENE_BOUNTY_DONE, bountyLink(b), doneValues);
    }

    private void openAppeal(CraftBounty b, Long memberId, String role, String type, String content, String images)
    {
        CraftBountyAppeal appeal = new CraftBountyAppeal();
        appeal.setBountyId(b.getBountyId());
        appeal.setInitiatorId(memberId);
        appeal.setInitiatorRole(role);
        appeal.setAppealType(type);
        appeal.setFromStatus(b.getStatus());
        appeal.setCreateTime(new Date());
        bountyMapper.insertAppeal(appeal);
        insertEvidence(appeal.getAppealId(), memberId, role, content, images);
        b.setStatus(CraftBounty.APPEALING);
        b.setExtendDeadline(null);
        b.setCancelRequestBy(null);
        save(b);
        Long other = memberId.equals(b.getPublisherId()) ? b.getTakerId() : b.getPublisherId();
        notifyBounty(other, b, "悬赏收到申诉", "对方已发起申诉，可在悬赏详情补充陈述和证据，由门店仲裁");
    }

    private void insertEvidence(Long appealId, Long memberId, String role, String content, String images)
    {
        if (CONTACT.matcher(content).find()) throw new ServiceException("陈述不能包含联系方式");
        CraftBountyEvidence e = new CraftBountyEvidence();
        e.setAppealId(appealId);
        e.setMemberId(memberId);
        e.setRole(role);
        e.setContent(content);
        e.setImages(images);
        e.setCreateTime(new Date());
        bountyMapper.insertEvidence(e);
    }

    private void assertDifferentPerson(Long publisherId, Long takerId)
    {
        if (publisherId == null || takerId == null) return;
        if (publisherId.equals(takerId)) throw new ServiceException("不能接自己发布的悬赏");
        CraftMember pub = memberMapper.selectMemberById(publisherId);
        CraftMember taker = memberMapper.selectMemberById(takerId);
        if (pub == null || taker == null) return;
        if (pub.getUnionid() != null && !pub.getUnionid().isEmpty() && pub.getUnionid().equals(taker.getUnionid()))
        {
            throw new ServiceException("不能接取关联账号发布的悬赏");
        }
        if (pub.getPhone() != null && !pub.getPhone().isEmpty() && pub.getPhone().equals(taker.getPhone()))
        {
            throw new ServiceException("不能接取同手机号关联账号发布的悬赏");
        }
    }

    private static String newBountyNo()
    {
        return "B" + DateUtils.dateTimeNow(DateUtils.YYYYMMDDHHMMSS) + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }

    private void assertTakingLimit(Long memberId)
    {
        int max = ruleService.getInt("craft.bounty.maxTaking");
        if (bountyMapper.countTaking(memberId) >= max) throw new ServiceException("同时进行中的接单不能超过 " + max + " 个");
    }

    private CraftMember requireActiveMember(Long memberId, String action)
    {
        CraftMember member = memberMapper.selectMemberById(memberId);
        if (member == null || CraftMember.STATUS_DISABLED.equals(member.getStatus())) throw new ServiceException("会员不存在或已停用");
        // 发布或接取悬赏前必须绑定手机号（PRD 7.1 第 3 条）
        if (member.getPhone() == null || member.getPhone().isEmpty()) throw new ServiceException(action + "前请先绑定手机号");
        // 负积分期间不能发布悬赏（PRD 7.5.2 第 4 条）
        if ("发布悬赏".equals(action) && pointsService.getAccount(memberId).getAvailable() < 0) throw new ServiceException("积分为负，暂时不能发布悬赏");
        return member;
    }

    private CraftBounty lock(Long bountyId)
    {
        CraftBounty b = bountyId == null ? null : bountyMapper.selectBountyForUpdate(bountyId);
        if (b == null) throw new ServiceException("悬赏不存在");
        return b;
    }

    private CraftBounty lockAs(Long bountyId, Long memberId, String role)
    {
        CraftBounty b = lock(bountyId);
        Long owner = PUBLISHER.equals(role) ? b.getPublisherId() : b.getTakerId();
        if (owner == null || !owner.equals(memberId)) throw new ServiceException(PUBLISHER.equals(role) ? "只有发布人可以操作" : "只有接单人可以操作");
        return b;
    }

    private CraftBounty lockParty(Long bountyId, Long memberId)
    {
        CraftBounty b = lock(bountyId);
        if (!memberId.equals(b.getPublisherId()) && !memberId.equals(b.getTakerId())) throw new ServiceException("只有发布人和接单人可以操作");
        return b;
    }

    private void save(CraftBounty b)
    {
        b.setUpdateTime(new Date());
        bountyMapper.updateBounty(b);
    }

    /** 悬赏相关的站内消息，统一跳到悬赏详情（PRD 7.12） */
    private void notifyBounty(Long memberId, CraftBounty b, String title, String content)
    {
        if (memberId == null) return;
        messageService.notify(memberId, CraftMessage.BOUNTY, title + " · " + b.getTitle(), content, bountyLink(b));
    }

    private static String bountyLink(CraftBounty b) { return "/pages/bounty-detail/bounty-detail?id=" + b.getBountyId(); }

    private static String timeText(Date date) { return date == null ? "" : new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm").format(date); }

    private static final Map<String, String> RULING_TEXT = Map.of(
            "CONTINUE", "继续履约", "EXTEND", "延期完成", "REFUND", "全额退回发布人", "PAY", "全额结算给接单人", "SPLIT", "按比例分配");

    /** Set.of 不允许 contains(null)，请求参数缺失时按不在集合内处理 */
    private static boolean in(Set<String> set, String value) { return value != null && set.contains(value); }

    private static String text(String value, String label, int max, boolean required)
    {
        String v = value == null ? "" : value.trim();
        if (required && v.isEmpty()) throw new ServiceException("请填写" + label);
        if (v.length() > max) throw new ServiceException(label + "不能超过 " + max + " 个字符");
        return v;
    }

    /** 图片地址逗号分隔，只接受本系统上传的地址 */
    private static String images(String value, boolean required)
    {
        if (value == null || value.isBlank())
        {
            if (required) throw new ServiceException("请上传至少 1 张参考图");
            return "";
        }
        String[] parts = value.split(",");
        if (parts.length > MAX_IMAGES) throw new ServiceException("图片最多 " + MAX_IMAGES + " 张");
        for (String p : parts)
        {
            if (!p.trim().startsWith("/profile/")) throw new ServiceException("图片地址无效，请重新上传");
        }
        return String.join(",", Arrays.stream(parts).map(String::trim).toList());
    }
}
