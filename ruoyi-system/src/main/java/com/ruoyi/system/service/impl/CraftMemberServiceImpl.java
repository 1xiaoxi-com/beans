package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.CraftMember;
import com.ruoyi.system.mapper.CraftMemberMapper;
import com.ruoyi.system.service.ICraftBalanceService;
import com.ruoyi.system.service.ICraftInviteService;
import com.ruoyi.system.service.ICraftMemberCodeService;
import com.ruoyi.system.service.ICraftMemberService;
import com.ruoyi.system.service.ICraftPointsService;

@Service
public class CraftMemberServiceImpl implements ICraftMemberService
{
    private static final int NICKNAME_MAX_LENGTH = 30;
    private static final Set<String> REGISTER_SOURCES = Set.of("INVITE", "STORE_QR", "SHARE", "DIRECT");

    @Autowired
    private CraftMemberMapper memberMapper;

    @Autowired
    private ICraftMemberCodeService memberCodeService;

    @Autowired
    private ICraftInviteService inviteService;

    @Autowired
    private ICraftBalanceService balanceService;

    @Autowired
    private ICraftPointsService pointsService;

    @Override public List<CraftMember> selectMemberList(CraftMember member) { return memberMapper.selectMemberList(member); }
    @Override public CraftMember selectMemberById(Long memberId) { return memberMapper.selectMemberById(memberId); }

    @Override
    public CraftMember loginByOpenid(String openid, String unionid, String ip, String registerSource, String registerScene)
    {
        CraftMember member = memberMapper.selectMemberByOpenid(openid);
        if (member == null)
        {
            CraftMember created = new CraftMember();
            created.setOpenid(openid);
            created.setUnionid(unionid);
            created.setLastLoginIp(ip);
            // 注册时间用应用时钟：风控按注册到首单的间隔判断，不能受数据库时区影响
            created.setCreateTime(new Date());
            created.setRegisterSource(registerSource != null && REGISTER_SOURCES.contains(registerSource) ? registerSource : "DIRECT");
            created.setRegisterScene(registerScene == null || registerScene.length() <= 64 ? registerScene : registerScene.substring(0, 64));
            try
            {
                memberMapper.insertMember(created);
            }
            catch (DuplicateKeyException e)
            {
                // 同一用户并发首次登录，另一请求已完成注册
            }
            member = memberMapper.selectMemberByOpenid(openid);
            memberMapper.fillMemberNo(member.getMemberId());
            // 邀请关系只在首次注册时绑定（PRD 7.6.2），邀请码即邀请人会员号
            if (created.getMemberId() != null && "INVITE".equals(created.getRegisterSource())) inviteService.bindOnRegister(member.getMemberId(), registerScene);
        }
        if (CraftMember.STATUS_DISABLED.equals(member.getStatus())) throw new ServiceException("账号已停用，请联系门店", HttpStatus.FORBIDDEN);
        member.setUnionid(unionid);
        member.setLastLoginIp(ip);
        memberMapper.updateLogin(member);
        return memberMapper.selectMemberById(member.getMemberId());
    }

    @Override
    public CraftMember updateNickname(Long memberId, String nickname)
    {
        String value = nickname == null ? "" : nickname.trim();
        if (value.isEmpty()) throw new ServiceException("昵称不能为空");
        if (value.codePointCount(0, value.length()) > NICKNAME_MAX_LENGTH) throw new ServiceException("昵称不能超过" + NICKNAME_MAX_LENGTH + "个字符");
        CraftMember member = requireMember(memberId);
        member.setNickname(value);
        member.setAvatar(null);
        memberMapper.updateProfile(member);
        return memberMapper.selectMemberById(memberId);
    }

    @Override
    public CraftMember updateAvatar(Long memberId, String avatar)
    {
        CraftMember member = requireMember(memberId);
        member.setNickname(null);
        member.setAvatar(avatar);
        memberMapper.updateProfile(member);
        return memberMapper.selectMemberById(memberId);
    }

    @Override
    public CraftMember bindPhone(Long memberId, String phone, String countryCode)
    {
        if (phone == null || phone.isBlank()) throw new ServiceException("未获取到手机号");
        CraftMember member = requireMember(memberId);
        member.setPhone(phone);
        member.setCountryCode(countryCode);
        memberMapper.updatePhone(member);
        return memberMapper.selectMemberById(memberId);
    }

    @Override
    public int updateStatus(Long memberId, String status)
    {
        if (!CraftMember.STATUS_NORMAL.equals(status) && !CraftMember.STATUS_DISABLED.equals(status)) throw new ServiceException("无效的用户状态");
        CraftMember member = requireMember(memberId);
        member.setStatus(status);
        return memberMapper.updateStatus(member);
    }

    @Override
    public CraftMember lookupMember(String keyword)
    {
        String value = keyword == null ? "" : keyword.trim();
        if (value.isEmpty()) throw new ServiceException("请扫会员码，或输入会员号 / 手机号");
        if (memberCodeService.isMemberCode(value))
        {
            CraftMember member = memberMapper.selectMemberById(memberCodeService.consume(value));
            if (member == null) throw new ServiceException("会员不存在");
            if (CraftMember.STATUS_DISABLED.equals(member.getStatus())) throw new ServiceException("该会员已停用");
            return member;
        }
        List<CraftMember> members = memberMapper.selectMemberByKeyword(value.toUpperCase());
        if (members.isEmpty()) throw new ServiceException("未找到会员，请确认会员号或手机号");
        if (members.size() > 1) throw new ServiceException("该手机号对应多个会员，请改用会员码或会员号");
        return members.get(0);
    }

    @Override
    @Transactional
    public void adjust(Long memberId, String target, BigDecimal amount, String reason, String operator)
    {
        requireMember(memberId);
        String value = reason == null ? "" : reason.trim();
        if (value.isEmpty()) throw new ServiceException("请填写调整原因");
        if (value.length() > 200) throw new ServiceException("调整原因不能超过 200 个字符");
        if (amount == null || amount.signum() == 0) throw new ServiceException("调整数量不能为 0");
        // 业务单号：A + 时间戳 + 会员ID，同一会员同一秒只能调整一次，避免重复提交
        String bizNo = "A" + DateUtils.dateTimeNow(DateUtils.YYYYMMDDHHMMSS) + memberId;
        String sign = amount.signum() > 0 ? "增加" : "扣减";
        switch (target == null ? "" : target)
        {
            case "POINTS" -> {
                if (amount.stripTrailingZeros().scale() > 0) throw new ServiceException("积分必须是整数");
                pointsService.changeAvailable(memberId, ICraftPointsService.BIZ_ADJUST, bizNo, amount.intValueExact(), "后台调整 · " + sign + "积分", operator, value, false);
            }
            case "PRINCIPAL", "GIFT", "REBATE" -> {
                if (amount.scale() > 2) throw new ServiceException("金额最多两位小数");
                BigDecimal p = "PRINCIPAL".equals(target) ? amount : null;
                BigDecimal g = "GIFT".equals(target) ? amount : null;
                BigDecimal r = "REBATE".equals(target) ? amount : null;
                String part = "PRINCIPAL".equals(target) ? "本金" : "GIFT".equals(target) ? "赠送金" : "返利金";
                balanceService.change(memberId, ICraftBalanceService.BIZ_ADJUST, bizNo, p, g, r, "后台调整 · " + sign + part, operator, value, false);
            }
            default -> throw new ServiceException("请选择调整项目");
        }
    }

    private CraftMember requireMember(Long memberId)
    {
        CraftMember member = memberId == null ? null : memberMapper.selectMemberById(memberId);
        if (member == null) throw new ServiceException("用户不存在");
        return member;
    }
}
