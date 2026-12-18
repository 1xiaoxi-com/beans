package com.ruoyi.system.mapper;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.CraftInbound;

public interface CraftInboundMapper
{
    List<CraftInbound> selectInboundList(CraftInbound inbound);
    CraftInbound selectInboundById(Long inboundId);
    int insertInbound(CraftInbound inbound);
    int updateInbound(CraftInbound inbound);
    int deleteInboundById(Long inboundId);
    Map<String, Object> selectSummary();
}
