package com.ruoyi.system.service;

import java.math.BigDecimal;
import java.util.List;
import com.ruoyi.system.domain.CraftMember;

public interface ICraftMemberService
{
    List<CraftMember> selectMemberList(CraftMember member);
    CraftMember selectMemberById(Long memberId);

    /** 按 OpenID 登录，不存在则注册（记录注册来源，只在首次注册时生效）；已停用的用户抛出异常。 */
    CraftMember loginByOpenid(String openid, String unionid, String ip, String registerSource, String registerScene);

    /** 店员识别会员：会员码、会员号或手机号。会员码识别后即作废。 */
    CraftMember lookupMember(String keyword);

    CraftMember updateNickname(Long memberId, String nickname);
    CraftMember updateAvatar(Long memberId, String avatar);
    CraftMember bindPhone(Long memberId, String phone, String countryCode);
    int updateStatus(Long memberId, String status);

    /**
     * 后台手工调整余额或积分（PRD 7.5.2、8.3）。必须填写原因。
     *
     * @param target PRINCIPAL 本金 / GIFT 赠送金 / REBATE 返利金 / POINTS 积分
     * @param amount 正数增加，负数减少；积分必须是整数
     */
    void adjust(Long memberId, String target, BigDecimal amount, String reason, String operator);
}
