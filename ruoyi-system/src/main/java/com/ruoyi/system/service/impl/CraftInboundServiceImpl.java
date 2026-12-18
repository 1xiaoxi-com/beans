package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.CraftInbound;
import com.ruoyi.system.mapper.CraftInboundMapper;
import com.ruoyi.system.service.ICraftInboundService;

@Service
public class CraftInboundServiceImpl implements ICraftInboundService
{
    private static final Set<String> STORE_TYPES = Set.of("CRAFT", "NAIL");
    @Autowired
    private CraftInboundMapper inboundMapper;

    @Override public List<CraftInbound> selectInboundList(CraftInbound inbound) { return inboundMapper.selectInboundList(inbound); }
    @Override public CraftInbound selectInboundById(Long inboundId) { return inboundMapper.selectInboundById(inboundId); }
    @Override public Map<String, Object> selectSummary() { return inboundMapper.selectSummary(); }

    @Override
    public int saveInbound(CraftInbound inbound)
    {
        validate(inbound);
        if (inbound.getPurchaseTime() == null) inbound.setPurchaseTime(new Date());
        return inboundMapper.insertInbound(inbound);
    }

    @Override
    public int updateInbound(CraftInbound inbound)
    {
        if (inbound.getInboundId() == null || inboundMapper.selectInboundById(inbound.getInboundId()) == null) throw new ServiceException("购买记录不存在");
        validate(inbound);
        return inboundMapper.updateInbound(inbound);
    }

    @Override
    public int deleteInbound(Long inboundId)
    {
        if (inboundMapper.selectInboundById(inboundId) == null) throw new ServiceException("购买记录不存在");
        return inboundMapper.deleteInboundById(inboundId);
    }

    private void validate(CraftInbound inbound)
    {
        if (inbound == null || blank(inbound.getItemName()) || blank(inbound.getStoreName())) throw new ServiceException("购买物品和店铺名称不能为空");
        if (inbound.getStoreType() == null || !STORE_TYPES.contains(inbound.getStoreType())) throw new ServiceException("请选择有效的店铺类型");
        if (inbound.getQuantity() == null || inbound.getQuantity().compareTo(BigDecimal.ZERO) <= 0) throw new ServiceException("购买数量必须大于零");
        if (inbound.getTotalAmount() == null || inbound.getTotalAmount().compareTo(BigDecimal.ZERO) < 0) throw new ServiceException("总金额不能小于零");
    }

    private boolean blank(String value) { return value == null || value.isBlank(); }
}
