package com.ruoyi.system.mapper;

import java.math.BigDecimal;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.CraftBalanceAccount;
import com.ruoyi.system.domain.CraftBalanceLog;

public interface CraftBalanceMapper
{
    CraftBalanceAccount selectAccount(Long memberId);
    CraftBalanceAccount selectAccountForUpdate(Long memberId);
    int insertAccountIfAbsent(Long memberId);
    int updateAccount(@Param("memberId") Long memberId, @Param("principal") BigDecimal principal, @Param("gift") BigDecimal gift,
            @Param("rebate") BigDecimal rebate, @Param("giftUsed") BigDecimal giftUsed, @Param("version") int version);
    int changeFrozen(@Param("memberId") Long memberId, @Param("delta") BigDecimal delta);
    int settleWithdraw(@Param("memberId") Long memberId, @Param("frozen") BigDecimal frozen);
    int insertLog(CraftBalanceLog log);
    List<CraftBalanceLog> selectLogList(CraftBalanceLog log);
    CraftBalanceLog selectLogByBiz(@Param("bizType") String bizType, @Param("bizNo") String bizNo, @Param("memberId") Long memberId);
}
