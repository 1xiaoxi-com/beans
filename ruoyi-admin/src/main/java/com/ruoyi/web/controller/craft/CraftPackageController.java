package com.ruoyi.web.controller.craft;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.CraftPackage;
import com.ruoyi.system.service.ICraftPackageService;

/** 小程序团购套餐 */
@RestController
@RequestMapping("/craft/package")
public class CraftPackageController extends BaseController
{
    @Autowired
    private ICraftPackageService packageService;

    @PreAuthorize("@ss.hasPermi('craft:package:list')")
    @GetMapping("/list")
    public TableDataInfo list(CraftPackage pkg) { startPage(); List<CraftPackage> list = packageService.selectPackageList(pkg); return getDataTable(list); }

    @PreAuthorize("@ss.hasPermi('craft:package:list')")
    @GetMapping("/{packageId}")
    public AjaxResult getInfo(@PathVariable Long packageId) { return success(packageService.selectPackageById(packageId)); }

    @PreAuthorize("@ss.hasPermi('craft:package:add')")
    @Log(title = "团购套餐", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody CraftPackage pkg) { pkg.setCreateBy(getUsername()); return toAjax(packageService.insertPackage(pkg)); }

    @PreAuthorize("@ss.hasPermi('craft:package:edit')")
    @Log(title = "团购套餐", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody CraftPackage pkg) { pkg.setUpdateBy(getUsername()); return toAjax(packageService.updatePackage(pkg)); }

    @PreAuthorize("@ss.hasPermi('craft:package:remove')")
    @Log(title = "团购套餐", businessType = BusinessType.DELETE)
    @DeleteMapping("/{packageIds}")
    public AjaxResult remove(@PathVariable Long[] packageIds) { return toAjax(packageService.deletePackageByIds(packageIds)); }

    /** 匹配试算：输入开台时长，返回会匹配到的拼豆套餐 */
    @PreAuthorize("@ss.hasPermi('craft:package:list')")
    @GetMapping("/match")
    public AjaxResult match(@RequestParam int minutes)
    {
        Map<String, Object> result = new HashMap<>();
        result.put("minutes", minutes);
        result.put("package", packageService.matchByDuration(CraftPackage.BIZ_BEAD, Math.max(0, minutes)));
        return success(result);
    }
}
