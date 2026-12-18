package com.ruoyi.web.controller.app;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.system.service.ICraftHomeContentService;
import com.ruoyi.system.service.ICraftPackageService;
import com.ruoyi.system.service.ICraftRuleService;

/**
 * 小程序首页内容。小程序没有游客态，接口要求登录。
 * 只返回小程序展示需要的字段，不返回创建人、上下架状态等后台字段。
 */
@RestController
@RequestMapping("/app/home")
public class AppHomeController extends BaseController
{
    @Autowired
    private ICraftHomeContentService contentService;

    @Autowired
    private ICraftPackageService packageService;

    @Autowired
    private ICraftRuleService ruleService;

    /** 首页轮播图与公告：仅返回已上架且在展示时间内的内容，按排序号排列 */
    @GetMapping("/content")
    public AjaxResult content()
    {
        List<Map<String, Object>> banners = contentService.selectActiveBanners().stream().map(b -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", b.getBannerId());
            item.put("title", b.getTitle());
            item.put("subTitle", b.getSubTitle());
            item.put("tag", b.getTag());
            item.put("imageUrl", b.getImageUrl());
            item.put("bgStart", b.getBgStart());
            item.put("bgEnd", b.getBgEnd());
            item.put("linkType", b.getLinkType());
            item.put("linkUrl", b.getLinkUrl());
            return item;
        }).toList();
        List<Map<String, Object>> notices = contentService.selectActiveNotices().stream().map(n -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", n.getNoticeId());
            item.put("content", n.getContent());
            item.put("linkType", n.getLinkType());
            item.put("linkUrl", n.getLinkUrl());
            return item;
        }).toList();
        Map<String, Object> result = new HashMap<>();
        result.put("banners", banners);
        result.put("notices", notices);
        result.put("store", ruleService.storeInfo());
        return success(result);
    }

    /** 小程序团购套餐：已上架的套餐，展示储值价与平台参考价对比 */
    @GetMapping("/packages")
    public AjaxResult packages()
    {
        List<Map<String, Object>> list = packageService.selectActivePackages().stream().map(p -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", p.getPackageId());
            item.put("name", p.getPackageName());
            item.put("bizType", p.getBizType());
            item.put("durationMinutes", p.getDurationMinutes());
            item.put("storedPrice", p.getStoredPrice());
            item.put("platformPrice", p.getPlatformPrice());
            item.put("saving", p.getPlatformPrice() == null ? null : p.getPlatformPrice().subtract(p.getStoredPrice()).max(BigDecimal.ZERO));
            item.put("points", p.getPoints());
            item.put("cover", p.getCover());
            item.put("description", p.getDescription());
            return item;
        }).toList();
        return success(list);
    }
}
