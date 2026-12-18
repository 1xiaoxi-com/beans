package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.CraftInbound;

public interface ICraftInboundService
{
    List<CraftInbound> selectInboundList(CraftInbound inbound);
    CraftInbound selectInboundById(Long inboundId);
    int saveInbound(CraftInbound inbound);
    int updateInbound(CraftInbound inbound);
    int deleteInbound(Long inboundId);
    Map<String, Object> selectSummary();
}
