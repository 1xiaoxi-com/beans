package com.ruoyi.web.controller.craft;

import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.service.ICraftRuleService;

/** 业务规则 */
@RestController
@RequestMapping("/craft/rule")
public class CraftRuleController extends BaseController
{
    @Autowired
    private ICraftRuleService ruleService;

    @PreAuthorize("@ss.hasPermi('craft:rule:list')")
    @GetMapping
    public AjaxResult list() { return success(ruleService.listRules()); }

    @PreAuthorize("@ss.hasPermi('craft:rule:edit')")
    @Log(title = "业务规则", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult update(@RequestBody Map<String, String> values) { ruleService.updateRules(values, getUsername()); return success(); }
}
