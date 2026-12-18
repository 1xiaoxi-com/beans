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
import com.ruoyi.system.domain.CraftNotice;
import com.ruoyi.system.service.ICraftHomeContentService;

/** 小程序首页公告管理。 */
@RestController
@RequestMapping("/craft/content/notice")
public class CraftNoticeController extends BaseController
{
    @Autowired
    private ICraftHomeContentService contentService;

    @PreAuthorize("@ss.hasPermi('craft:notice:list')")
    @GetMapping("/list") public TableDataInfo list(CraftNotice notice) { startPage(); List<CraftNotice> list = contentService.selectNoticeList(notice); return getDataTable(list); }

    @PreAuthorize("@ss.hasPermi('craft:notice:query')")
    @GetMapping("/{noticeId}") public AjaxResult getInfo(@PathVariable Long noticeId) { return success(contentService.selectNoticeById(noticeId)); }

    @PreAuthorize("@ss.hasPermi('craft:notice:add')") @Log(title = "公告管理", businessType = BusinessType.INSERT)
    @PostMapping public AjaxResult add(@RequestBody CraftNotice notice) { notice.setCreateBy(getUsername()); return toAjax(contentService.saveNotice(notice)); }

    @PreAuthorize("@ss.hasPermi('craft:notice:edit')") @Log(title = "公告管理", businessType = BusinessType.UPDATE)
    @PutMapping public AjaxResult edit(@RequestBody CraftNotice notice) { notice.setUpdateBy(getUsername()); return toAjax(contentService.updateNotice(notice)); }

    @PreAuthorize("@ss.hasPermi('craft:notice:edit')") @Log(title = "公告管理", businessType = BusinessType.UPDATE)
    @PutMapping("/{noticeId}/status") public AjaxResult changeStatus(@PathVariable Long noticeId, @RequestBody CraftNotice notice) { return toAjax(contentService.changeNoticeStatus(noticeId, notice.getStatus(), getUsername())); }

    @PreAuthorize("@ss.hasPermi('craft:notice:remove')") @Log(title = "公告管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{noticeId}") public AjaxResult remove(@PathVariable Long noticeId) { return toAjax(contentService.deleteNotice(noticeId)); }
}
