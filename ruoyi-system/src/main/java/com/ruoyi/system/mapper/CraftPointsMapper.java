package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.CraftPointsAccount;
import com.ruoyi.system.domain.CraftPointsLog;

public interface CraftPointsMapper
{
    CraftPointsAccount selectAccount(Long memberId);
    CraftPointsAccount selectAccountForUpdate(Long memberId);
    int insertAccountIfAbsent(Long memberId);
    int updateAccount(@Param("memberId") Long memberId, @Param("changeAvailable") int changeAvailable, @Param("changeFrozen") int changeFrozen,
            @Param("earned") int earned, @Param("version") int version);
    int insertLog(CraftPointsLog log);
    List<CraftPointsLog> selectLogList(CraftPointsLog log);
    CraftPointsLog selectLogByBiz(@Param("bizType") String bizType, @Param("bizNo") String bizNo, @Param("memberId") Long memberId);
}
