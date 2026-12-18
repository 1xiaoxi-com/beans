package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.CraftNailTechnician;
import com.ruoyi.system.mapper.CraftNailTechnicianMapper;
import com.ruoyi.system.service.ICraftNailTechnicianService;

@Service
public class CraftNailTechnicianServiceImpl implements ICraftNailTechnicianService
{
    @Autowired
    private CraftNailTechnicianMapper technicianMapper;

    @Override
    public List<CraftNailTechnician> selectTechnicianList(CraftNailTechnician query)
    {
        return technicianMapper.selectTechnicianList(query == null ? new CraftNailTechnician() : query);
    }

    @Override
    public List<CraftNailTechnician> selectEnabledTechnicians()
    {
        return technicianMapper.selectEnabledTechnicians();
    }

    @Override
    public CraftNailTechnician selectTechnicianById(Long technicianId)
    {
        return technicianMapper.selectTechnicianById(technicianId);
    }

    @Override
    @Transactional
    public CraftNailTechnician create(CraftNailTechnician technician, String operator)
    {
        validate(technician);
        technician.setCreateBy(operator);
        technicianMapper.insertTechnician(technician);
        return technicianMapper.selectTechnicianById(technician.getTechnicianId());
    }

    @Override
    @Transactional
    public void update(CraftNailTechnician technician, String operator)
    {
        if (technician == null || technician.getTechnicianId() == null) throw new ServiceException("美甲师ID不能为空");
        validate(technician);
        technician.setUpdateBy(operator);
        if (technicianMapper.updateTechnician(technician) != 1) throw new ServiceException("美甲师不存在");
    }

    @Override
    @Transactional
    public void delete(Long technicianId, String operator)
    {
        if (technicianId == null || technicianMapper.softDeleteTechnician(technicianId, operator) != 1)
        {
            throw new ServiceException("美甲师不存在");
        }
    }

    private void validate(CraftNailTechnician t)
    {
        if (t == null || t.getName() == null || t.getName().isBlank()) throw new ServiceException("请填写美甲师姓名");
        t.setName(cut(t.getName().trim(), 30));
        t.setTitle(t.getTitle() == null ? "" : cut(t.getTitle().trim(), 30));
        t.setSpecialty(t.getSpecialty() == null ? "" : cut(t.getSpecialty().trim(), 120));
        t.setPhone(t.getPhone() == null ? "" : cut(t.getPhone().trim(), 20));
        t.setAvatar(t.getAvatar() == null ? "" : cut(t.getAvatar().trim(), 255));
        t.setRemark(t.getRemark() == null ? "" : cut(t.getRemark().trim(), 200));
        if (t.getSortOrder() == null) t.setSortOrder(0);
        if (t.getEnabled() == null) t.setEnabled(true);
    }

    private static String cut(String s, int max) { return s.length() > max ? s.substring(0, max) : s; }
}
