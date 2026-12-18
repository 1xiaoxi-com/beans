package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.CraftBanner;
import com.ruoyi.system.domain.CraftNotice;

/** 小程序首页内容：轮播图与公告。 */
public interface ICraftHomeContentService
{
    List<CraftBanner> selectBannerList(CraftBanner banner);
    CraftBanner selectBannerById(Long bannerId);
    int saveBanner(CraftBanner banner);
    int updateBanner(CraftBanner banner);
    int changeBannerStatus(Long bannerId, String status, String username);
    int deleteBanner(Long bannerId);

    List<CraftNotice> selectNoticeList(CraftNotice notice);
    CraftNotice selectNoticeById(Long noticeId);
    int saveNotice(CraftNotice notice);
    int updateNotice(CraftNotice notice);
    int changeNoticeStatus(Long noticeId, String status, String username);
    int deleteNotice(Long noticeId);

    /** 小程序首页当前生效的轮播图 */
    List<CraftBanner> selectActiveBanners();

    /** 小程序首页当前生效的公告 */
    List<CraftNotice> selectActiveNotices();
}
