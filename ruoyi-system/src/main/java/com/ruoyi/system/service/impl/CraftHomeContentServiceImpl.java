package com.ruoyi.system.service.impl;

import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.CraftBanner;
import com.ruoyi.system.domain.CraftNotice;
import com.ruoyi.system.mapper.CraftHomeContentMapper;
import com.ruoyi.system.service.ICraftHomeContentService;

@Service
public class CraftHomeContentServiceImpl implements ICraftHomeContentService
{
    public static final String STATUS_ONLINE = "0";
    public static final String STATUS_OFFLINE = "1";
    public static final String LINK_NONE = "NONE";
    public static final String LINK_PAGE = "PAGE";

    /** 首页最多展示的数量，避免运营误配置过多影响加载 */
    private static final int MAX_ACTIVE_BANNERS = 10;
    private static final int MAX_ACTIVE_NOTICES = 10;

    private static final Set<String> STATUSES = Set.of(STATUS_ONLINE, STATUS_OFFLINE);
    private static final Set<String> LINK_TYPES = Set.of(LINK_NONE, LINK_PAGE);
    private static final Pattern COLOR = Pattern.compile("^#[0-9A-Fa-f]{6}$");
    /** 小程序页面路径，如 /pages/reward/reward 或 /pages/detail/detail?id=1 */
    private static final Pattern PAGE_PATH = Pattern.compile("^/pages/[A-Za-z0-9_\\-/]+(\\?[A-Za-z0-9_\\-=&%.]*)?$");

    @Autowired
    private CraftHomeContentMapper contentMapper;

    /* ===================== 轮播图 ===================== */

    @Override public List<CraftBanner> selectBannerList(CraftBanner banner) { return contentMapper.selectBannerList(banner); }
    @Override public CraftBanner selectBannerById(Long bannerId) { return contentMapper.selectBannerById(bannerId); }

    @Override
    public int saveBanner(CraftBanner banner)
    {
        validateBanner(banner);
        return contentMapper.insertBanner(banner);
    }

    @Override
    public int updateBanner(CraftBanner banner)
    {
        requireBanner(banner == null ? null : banner.getBannerId());
        validateBanner(banner);
        return contentMapper.updateBanner(banner);
    }

    @Override
    public int changeBannerStatus(Long bannerId, String status, String username)
    {
        requireStatus(status);
        CraftBanner banner = requireBanner(bannerId);
        banner.setStatus(status);
        banner.setUpdateBy(username);
        return contentMapper.updateBannerStatus(banner);
    }

    @Override
    public int deleteBanner(Long bannerId)
    {
        requireBanner(bannerId);
        return contentMapper.deleteBannerById(bannerId);
    }

    @Override
    public List<CraftBanner> selectActiveBanners()
    {
        return contentMapper.selectActiveBanners(new Date(), MAX_ACTIVE_BANNERS);
    }

    private CraftBanner requireBanner(Long bannerId)
    {
        CraftBanner banner = bannerId == null ? null : contentMapper.selectBannerById(bannerId);
        if (banner == null) throw new ServiceException("轮播图不存在");
        return banner;
    }

    private void validateBanner(CraftBanner banner)
    {
        if (banner == null || blank(banner.getTitle())) throw new ServiceException("标题不能为空");
        banner.setTitle(banner.getTitle().trim());
        if (length(banner.getTitle()) > 50) throw new ServiceException("标题不能超过50个字");
        banner.setSubTitle(trim(banner.getSubTitle()));
        if (length(banner.getSubTitle()) > 100) throw new ServiceException("副标题不能超过100个字");
        banner.setTag(trim(banner.getTag()));
        if (length(banner.getTag()) > 4) throw new ServiceException("角标不能超过4个字");
        banner.setImageUrl(trim(banner.getImageUrl()));
        if (banner.getImageUrl().length() > 255) throw new ServiceException("图片地址过长");
        if (blank(banner.getBgStart())) banner.setBgStart("#4DA3FF");
        if (blank(banner.getBgEnd())) banner.setBgEnd("#007AFF");
        if (!COLOR.matcher(banner.getBgStart()).matches() || !COLOR.matcher(banner.getBgEnd()).matches()) throw new ServiceException("背景色格式不正确，应为 #RRGGBB");
        normalizeCommon(banner.getLinkType(), banner.getLinkUrl(), banner.getStatus(), banner.getStartTime(), banner.getEndTime());
        banner.setLinkType(blank(banner.getLinkType()) ? LINK_NONE : banner.getLinkType());
        banner.setLinkUrl(LINK_PAGE.equals(banner.getLinkType()) ? banner.getLinkUrl().trim() : "");
        if (banner.getSortOrder() == null) banner.setSortOrder(0);
        if (blank(banner.getStatus())) banner.setStatus(STATUS_OFFLINE);
    }

    /* ===================== 公告 ===================== */

    @Override public List<CraftNotice> selectNoticeList(CraftNotice notice) { return contentMapper.selectNoticeList(notice); }
    @Override public CraftNotice selectNoticeById(Long noticeId) { return contentMapper.selectNoticeById(noticeId); }

    @Override
    public int saveNotice(CraftNotice notice)
    {
        validateNotice(notice);
        return contentMapper.insertNotice(notice);
    }

    @Override
    public int updateNotice(CraftNotice notice)
    {
        requireNotice(notice == null ? null : notice.getNoticeId());
        validateNotice(notice);
        return contentMapper.updateNotice(notice);
    }

    @Override
    public int changeNoticeStatus(Long noticeId, String status, String username)
    {
        requireStatus(status);
        CraftNotice notice = requireNotice(noticeId);
        notice.setStatus(status);
        notice.setUpdateBy(username);
        return contentMapper.updateNoticeStatus(notice);
    }

    @Override
    public int deleteNotice(Long noticeId)
    {
        requireNotice(noticeId);
        return contentMapper.deleteNoticeById(noticeId);
    }

    @Override
    public List<CraftNotice> selectActiveNotices()
    {
        return contentMapper.selectActiveNotices(new Date(), MAX_ACTIVE_NOTICES);
    }

    private CraftNotice requireNotice(Long noticeId)
    {
        CraftNotice notice = noticeId == null ? null : contentMapper.selectNoticeById(noticeId);
        if (notice == null) throw new ServiceException("公告不存在");
        return notice;
    }

    private void validateNotice(CraftNotice notice)
    {
        if (notice == null || blank(notice.getContent())) throw new ServiceException("公告内容不能为空");
        notice.setContent(notice.getContent().trim());
        if (length(notice.getContent()) > 100) throw new ServiceException("公告内容不能超过100个字");
        normalizeCommon(notice.getLinkType(), notice.getLinkUrl(), notice.getStatus(), notice.getStartTime(), notice.getEndTime());
        notice.setLinkType(blank(notice.getLinkType()) ? LINK_NONE : notice.getLinkType());
        notice.setLinkUrl(LINK_PAGE.equals(notice.getLinkType()) ? notice.getLinkUrl().trim() : "");
        if (notice.getSortOrder() == null) notice.setSortOrder(0);
        if (blank(notice.getStatus())) notice.setStatus(STATUS_OFFLINE);
    }

    /* ===================== 通用校验 ===================== */

    /** 校验跳转、状态与展示时间段（轮播图和公告规则一致） */
    private void normalizeCommon(String linkType, String linkUrl, String status, Date startTime, Date endTime)
    {
        String type = blank(linkType) ? LINK_NONE : linkType;
        if (!LINK_TYPES.contains(type)) throw new ServiceException("无效的跳转类型");
        if (LINK_PAGE.equals(type) && (blank(linkUrl) || !PAGE_PATH.matcher(linkUrl.trim()).matches()))
        {
            throw new ServiceException("跳转页面格式不正确，应以 /pages/ 开头，例如 /pages/reward/reward");
        }
        if (!blank(status)) requireStatus(status);
        if (startTime != null && endTime != null && !endTime.after(startTime)) throw new ServiceException("结束时间必须晚于开始时间");
    }

    private void requireStatus(String status)
    {
        if (status == null || !STATUSES.contains(status)) throw new ServiceException("无效的上架状态");
    }

    private static boolean blank(String value) { return value == null || value.isBlank(); }
    private static String trim(String value) { return value == null ? "" : value.trim(); }
    private static int length(String value) { return value == null ? 0 : value.codePointCount(0, value.length()); }
}
