package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.CraftMessage;

public interface CraftMessageMapper
{
    int insertMessage(CraftMessage message);
    List<CraftMessage> selectMemberMessages(@Param("memberId") Long memberId, @Param("type") String type);
    int countUnread(Long memberId);
    int markRead(@Param("memberId") Long memberId, @Param("messageId") Long messageId);
    int markAllRead(Long memberId);
}
