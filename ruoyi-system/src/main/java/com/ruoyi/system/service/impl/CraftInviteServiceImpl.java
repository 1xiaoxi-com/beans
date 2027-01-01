package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.CraftInvite;
import com.ruoyi.system.domain.CraftMember;
import com.ruoyi.system.domain.CraftRebate;
import com.ruoyi.system.domain.CraftSettlement;
import com.ruoyi.system.mapper.CraftInviteMapper;
import com.ruoyi.system.mapper.CraftMemberMapper;
import com.ruoyi.system.service.ICraftBalanceService;
import com.ruoyi.system.service.ICraftInviteService;
import com.ruoyi.system.service.ICraftPointsService;
import com.ruoyi.system.service.ICraftRuleService;

@Service
public class CraftInviteServiceImpl implements ICraftInviteService
{
    @Autowired
    private CraftInviteMapper inviteMapper;

    @Autowired
    private CraftMemberMapper memberMapper;

    @Autowired
    private ICraftBalanceService balanceService;

    @Autowired
    private ICraftPointsService pointsService;

    @Autowired
    private ICraftRuleService ruleService;

    @Override
    public void bindOnRegister(Long inviteeId, String inviteCode)
    {
        if (inviteeId == null || inviteCode == null || inviteCode.isBlank()) return;
        // 邀请码就是邀请人的会员号
        List<CraftMember> found = memberMapper.selectMemberByKeyword(inviteCode.trim().toUpperCase());
        CraftMember inviter = found.size() == 1 && inviteCode.trim().toUpperCase().equals(found.get(0).getMemberNo()) ? found.get(0) : null;
        if (inviter == null || inviter.getMemberId().equals(inviteeId)) return;
        CraftMember invitee = memberMapper.selectMemberById(inviteeId);
        if (invitee == null) return;

        Date now = new Date();
        CraftInvite invite = new CraftInvite();
        invite.setInviteeId(inviteeId);
        invite.setInviterId(inviter.getMemberId());
        invite.setBindTime(now);
        invite.setRiskStatus(CraftInvite.RISK_NORMAL);
        // 风控：同一 UnionID，或短时间内邀请注册人数超过上限（PRD 7.6.3 第 5 条）
        String reason = null;
        if (invitee.getUnionid() != null && invitee.getUnionid().equals(inviter.getUnionid()))
        {
            reason = "邀请人与被邀请人为同一微信开放平台账号";
        }
        else
        {
            int window = ruleService.getInt("craft.invite.risk.windowMinutes");
            int max = ruleService.getInt("craft.invite.risk.maxInvites");
            int recent = inviteMapper.countInvitesSince(inviter.getMemberId(), new Date(now.getTime() - window * 60_000L));
            if (recent + 1 > max) reason = window + " 分钟内邀请注册 " + (recent + 1) + " 人，超过 " + max + " 人";
        }
        if (reason != null)
        {
            invite.setRiskStatus(CraftInvite.RISK_SUSPECT);
            invite.setRiskReason(reason);
        }
        // insert ignore：已有邀请关系时不覆盖，保证只在首次绑定
        inviteMapper.insertInvite(invite);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void onSettled(CraftSettlement settlement, String operator)
    {
        if (settlement.getMemberId() == null || settlement.getItems() == null || settlement.getItems().isEmpty()) return;
        CraftInvite invite = inviteMapper.selectInviteForUpdate(settlement.getMemberId());
        if (invite == null || CraftInvite.RISK_REJECTED.equals(invite.getRiskStatus())) return;

        // 风控：邀请人与被邀请人手机号相同，或注册后极短时间内完成首单
        boolean first = invite.getFirstSettleId() == null;
        if (CraftInvite.RISK_NORMAL.equals(invite.getRiskStatus()))
        {
            String reason = phoneRisk(invite);
            if (reason == null && first)
            {
                int quick = ruleService.getInt("craft.invite.risk.quickSettleMinutes");
                CraftMember invitee = memberMapper.selectMemberById(invite.getInviteeId());
                if (quick > 0 && invitee != null && invitee.getCreateTime() != null
                        && settlement.getCloseTime().getTime() - invitee.getCreateTime().getTime() < quick * 60_000L)
                {
                    reason = "注册后 " + quick + " 分钟内完成首次结算";
                }
            }
            if (reason != null)
            {
                inviteMapper.updateRisk(invite.getInviteeId(), CraftInvite.RISK_SUSPECT, reason);
                invite.setRiskStatus(CraftInvite.RISK_SUSPECT);
            }
        }

        // 返利上限：次数（含首次到店奖励）、自绑定起的天数，0 表示不限
        int maxTimes = ruleService.getInt("craft.invite.maxTimes");
        int maxDays = ruleService.getInt("craft.invite.maxDays");
        boolean overTimes = maxTimes > 0 && inviteMapper.countEffectiveRebates(invite.getInviteeId()) >= maxTimes;
        boolean overDays = maxDays > 0 && settlement.getCloseTime().getTime() - invite.getBindTime().getTime() > maxDays * 86_400_000L;

        if (first) inviteMapper.updateFirstSettle(invite.getInviteeId(), settlement.getSettleId(), settlement.getCloseTime());
        if (overTimes || overDays) return;

        BigDecimal discount = settlement.getCouponDiscount() == null ? BigDecimal.ZERO : settlement.getCouponDiscount();
        BigDecimal base = settlement.getStoredAmount().subtract(discount);
        if (base.signum() < 0) base = BigDecimal.ZERO;
        Map<String, Object> snapshot = new LinkedHashMap<>();
        CraftRebate rebate = new CraftRebate();
        rebate.setInviteeId(invite.getInviteeId());
        rebate.setInviterId(invite.getInviterId());
        rebate.setSettleId(settlement.getSettleId());
        rebate.setSettleNo(settlement.getSettleNo());
        rebate.setPayChannel(settlement.getPayChannel());
        rebate.setBaseAmount(base);
        rebate.setCreateTime(new Date());
        if (first)
        {
            rebate.setRebateType(CraftRebate.TYPE_FIRST);
            rebate.setAmount(ruleService.getDecimal("craft.invite.firstReward").setScale(2, RoundingMode.HALF_UP));
            rebate.setNewcomerPoints(ruleService.getInt("craft.invite.newcomerPoints"));
            snapshot.put("firstReward", rebate.getAmount());
            snapshot.put("newcomerPoints", rebate.getNewcomerPoints());
        }
        else
        {
            BigDecimal rate = ruleService.getDecimal("craft.invite.rate." + settlement.getPayChannel());
            rebate.setRebateType(CraftRebate.TYPE_CONTINUE);
            rebate.setRate(rate);
            rebate.setAmount(base.multiply(rate).divide(BigDecimal.valueOf(100), 2, RoundingMode.DOWN));
            rebate.setNewcomerPoints(0);
            snapshot.put("rate", rate);
        }
        snapshot.put("maxTimes", maxTimes);
        snapshot.put("maxDays", maxDays);
        rebate.setRuleSnapshot(JSON.toJSONString(snapshot));
        boolean suspect = CraftInvite.RISK_SUSPECT.equals(invite.getRiskStatus());
        rebate.setStatus(suspect ? CraftRebate.STATUS_PENDING : CraftRebate.STATUS_GRANTED);
        if (rebate.getAmount().signum() <= 0 && rebate.getNewcomerPoints() <= 0) return;
        inviteMapper.insertRebate(rebate);
        if (!suspect) grant(rebate, operator);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void onSettleRevoked(CraftSettlement settlement, String operator)
    {
        if (settlement.getMemberId() == null) return;
        inviteMapper.clearFirstSettle(settlement.getMemberId(), settlement.getSettleId());
        CraftRebate rebate = inviteMapper.selectRebateBySettleForUpdate(settlement.getSettleId());
        if (rebate == null) return;
        Date now = new Date();
        if (CraftRebate.STATUS_GRANTED.equals(rebate.getStatus()))
        {
            if (inviteMapper.updateRebateStatus(rebate.getRebateId(), CraftRebate.STATUS_GRANTED, CraftRebate.STATUS_REVOKED, operator, now) != 1) return;
            // 邀请人返利金不足时允许为负，之后的返利优先抵扣（PRD 7.6.3 第 2 条）
            if (rebate.getAmount().signum() > 0)
            {
                balanceService.change(rebate.getInviterId(), ICraftBalanceService.BIZ_REBATE_REVOKE, rebate.getSettleNo(), null, null, rebate.getAmount().negate(),
                        "返利冲回 · 好友消费撤销", operator, null, true);
            }
            if (rebate.getNewcomerPoints() > 0)
            {
                pointsService.changeAvailable(rebate.getInviteeId(), ICraftPointsService.BIZ_NEWCOMER_REVOKE, rebate.getSettleNo(), -rebate.getNewcomerPoints(),
                        "新人礼冲回", operator, null, true);
            }
        }
        else if (CraftRebate.STATUS_PENDING.equals(rebate.getStatus()))
        {
            inviteMapper.updateRebateStatus(rebate.getRebateId(), CraftRebate.STATUS_PENDING, CraftRebate.STATUS_REVOKED, operator, now);
        }
    }

    @Override
    @Transactional
    public void review(Long inviteeId, boolean pass, String remark, String operator)
    {
        CraftInvite invite = inviteMapper.selectInviteForUpdate(inviteeId);
        if (invite == null) throw new ServiceException("邀请关系不存在");
        if (!CraftInvite.RISK_SUSPECT.equals(invite.getRiskStatus())) throw new ServiceException("该邀请关系不在待审核状态");
        String value = remark == null ? null : remark.trim();
        if (!pass && (value == null || value.isEmpty())) throw new ServiceException("作废必须填写原因");
        Date now = new Date();
        inviteMapper.reviewInvite(inviteeId, pass ? CraftInvite.RISK_PASSED : CraftInvite.RISK_REJECTED, operator, now, value);
        for (CraftRebate rebate : inviteMapper.selectRebatesByInviteeForUpdate(inviteeId, CraftRebate.STATUS_PENDING))
        {
            String target = pass ? CraftRebate.STATUS_GRANTED : CraftRebate.STATUS_VOIDED;
            if (inviteMapper.updateRebateStatus(rebate.getRebateId(), CraftRebate.STATUS_PENDING, target, operator, now) == 1 && pass) grant(rebate, operator);
        }
    }

    @Override public List<CraftInvite> selectInviteList(CraftInvite invite) { return inviteMapper.selectInviteList(invite); }
    @Override public List<java.util.Map<String, Object>> selectInviterSummary(CraftInvite invite) { return inviteMapper.selectInviterSummary(invite); }
    @Override public List<CraftRebate> selectRebateList(CraftRebate rebate) { return inviteMapper.selectRebateList(rebate); }
    @Override public Map<String, Object> stats(Long inviterId) { return inviteMapper.selectInviteStats(inviterId); }

    /** 返利金入邀请人余额，新人礼积分入被邀请人积分；业务单号用消费单号，重复调用只生效一次 */
    private void grant(CraftRebate rebate, String operator)
    {
        CraftMember invitee = memberMapper.selectMemberById(rebate.getInviteeId());
        String name = invitee == null || invitee.getNickname() == null || invitee.getNickname().isEmpty() ? "好友" : "好友" + maskName(invitee.getNickname());
        if (rebate.getAmount().signum() > 0)
        {
            String title = CraftRebate.TYPE_FIRST.equals(rebate.getRebateType()) ? "邀请返利 · " + name + "首次到店" : "邀请返利 · " + name + "到店消费";
            balanceService.change(rebate.getInviterId(), ICraftBalanceService.BIZ_REBATE, rebate.getSettleNo(), null, null, rebate.getAmount(), title, operator, null, false);
        }
        if (rebate.getNewcomerPoints() > 0)
        {
            pointsService.changeAvailable(rebate.getInviteeId(), ICraftPointsService.BIZ_NEWCOMER, rebate.getSettleNo(), rebate.getNewcomerPoints(),
                    "新人礼 · 首次到店", operator, null, false);
        }
    }

    private String phoneRisk(CraftInvite invite)
    {
        CraftMember invitee = memberMapper.selectMemberById(invite.getInviteeId());
        CraftMember inviter = memberMapper.selectMemberById(invite.getInviterId());
        if (invitee == null || inviter == null || invitee.getPhone() == null || invitee.getPhone().isEmpty()) return null;
        return invitee.getPhone().equals(inviter.getPhone()) ? "邀请人与被邀请人为同一手机号" : null;
    }

    /** 昵称脱敏：保留首字，其余用 * 代替 */
    public static String maskName(String nickname)
    {
        if (nickname == null || nickname.isEmpty()) return "";
        int first = nickname.offsetByCodePoints(0, 1);
        return nickname.substring(0, first) + "**";
    }
}
