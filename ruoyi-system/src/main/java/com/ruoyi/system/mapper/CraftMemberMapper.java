package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.CraftMember;

public interface CraftMemberMapper
{
    List<CraftMember> selectMemberList(CraftMember member);
    CraftMember selectMemberById(Long memberId);
    CraftMember selectMemberByOpenid(String openid);
    int insertMember(CraftMember member);
    int updateLogin(CraftMember member);
    int updateProfile(CraftMember member);
    int updatePhone(CraftMember member);
    int updateStatus(CraftMember member);
    int fillMemberNo(Long memberId);
    List<CraftMember> selectMemberByKeyword(String keyword);
}
