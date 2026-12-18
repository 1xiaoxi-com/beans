package com.ruoyi.web.controller.craft;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.CraftNailTechnician;
import com.ruoyi.system.service.ICraftNailTechnicianService;

@RestController
@RequestMapping("/craft/technician")
public class CraftNailTechnicianController extends BaseController
{
    @Autowired
    private ICraftNailTechnicianService technicianService;

    @PreAuthorize("@ss.hasPermi('craft:technician:list')")
    @GetMapping("/list")
    public TableDataInfo list(CraftNailTechnician query)
    {
        startPage();
        return getDataTable(technicianService.selectTechnicianList(query));
    }

    /** 下拉选项：返回全部在岗美甲师（开台/预约管理通用） */
    @PreAuthorize("@ss.hasAnyPermi('craft:technician:list,craft:table:list,craft:table:open')")
    @GetMapping("/options")
    public AjaxResult options()
    {
        return success(technicianService.selectEnabledTechnicians());
    }

    @PreAuthorize("@ss.hasPermi('craft:technician:edit')")
    @Log(title = "美甲师管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody CraftNailTechnician technician)
    {
        return success(technicianService.create(technician, getUsername()));
    }

    @PreAuthorize("@ss.hasPermi('craft:technician:edit')")
    @Log(title = "美甲师管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody CraftNailTechnician technician)
    {
        technicianService.update(technician, getUsername());
        return success();
    }

    @PreAuthorize("@ss.hasPermi('craft:technician:edit')")
    @Log(title = "美甲师管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{technicianId}")
    public AjaxResult remove(@PathVariable Long technicianId)
    {
        technicianService.delete(technicianId, getUsername());
        return success();
    }
}
