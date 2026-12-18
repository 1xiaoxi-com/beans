package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.CraftNailTechnician;

public interface ICraftNailTechnicianService
{
    List<CraftNailTechnician> selectTechnicianList(CraftNailTechnician query);
    List<CraftNailTechnician> selectEnabledTechnicians();
    CraftNailTechnician selectTechnicianById(Long technicianId);
    CraftNailTechnician create(CraftNailTechnician technician, String operator);
    void update(CraftNailTechnician technician, String operator);
    void delete(Long technicianId, String operator);
}
