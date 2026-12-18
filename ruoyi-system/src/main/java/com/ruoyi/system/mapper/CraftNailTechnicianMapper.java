package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.CraftNailTechnician;

public interface CraftNailTechnicianMapper
{
    List<CraftNailTechnician> selectTechnicianList(CraftNailTechnician query);
    List<CraftNailTechnician> selectEnabledTechnicians();
    CraftNailTechnician selectTechnicianById(Long technicianId);
    CraftNailTechnician selectTechnicianForUpdate(Long technicianId);
    int insertTechnician(CraftNailTechnician technician);
    int updateTechnician(CraftNailTechnician technician);
    int softDeleteTechnician(@Param("technicianId") Long technicianId, @Param("updateBy") String updateBy);
}
