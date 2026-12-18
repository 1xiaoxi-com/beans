package com.ruoyi.web.controller.craft;

import java.util.List;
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
import com.ruoyi.system.domain.CraftBanner;
import com.ruoyi.system.service.ICraftHomeContentService;

/** 小程序首页轮播图管理。 */
@RestController
@RequestMapping("/craft/content/banner")
public class CraftBannerController extends BaseController
{
    @Autowired
    private ICraftHomeContentService contentService;

    @PreAuthorize("@ss.hasPermi('craft:banner:list')")
    @GetMapping("/list") public TableDataInfo list(CraftBanner banner) { startPage(); List<CraftBanner> list = contentService.selectBannerList(banner); return getDataTable(list); }

    @PreAuthorize("@ss.hasPermi('craft:banner:query')")
    @GetMapping("/{bannerId}") public AjaxResult getInfo(@PathVariable Long bannerId) { return success(contentService.selectBannerById(bannerId)); }

    @PreAuthorize("@ss.hasPermi('craft:banner:add')") @Log(title = "轮播图管理", businessType = BusinessType.INSERT)
    @PostMapping public AjaxResult add(@RequestBody CraftBanner banner) { banner.setCreateBy(getUsername()); return toAjax(contentService.saveBanner(banner)); }

    @PreAuthorize("@ss.hasPermi('craft:banner:edit')") @Log(title = "轮播图管理", businessType = BusinessType.UPDATE)
    @PutMapping public AjaxResult edit(@RequestBody CraftBanner banner) { banner.setUpdateBy(getUsername()); return toAjax(contentService.updateBanner(banner)); }

    @PreAuthorize("@ss.hasPermi('craft:banner:edit')") @Log(title = "轮播图管理", businessType = BusinessType.UPDATE)
    @PutMapping("/{bannerId}/status") public AjaxResult changeStatus(@PathVariable Long bannerId, @RequestBody CraftBanner banner) { return toAjax(contentService.changeBannerStatus(bannerId, banner.getStatus(), getUsername())); }

    @PreAuthorize("@ss.hasPermi('craft:banner:remove')") @Log(title = "轮播图管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{bannerId}") public AjaxResult remove(@PathVariable Long bannerId) { return toAjax(contentService.deleteBanner(bannerId)); }
}
