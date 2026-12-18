package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.CraftBanner;
import com.ruoyi.system.domain.CraftNotice;

/** 小程序首页内容：轮播图与公告。 */
public interface CraftHomeContentMapper
{
    List<CraftBanner> selectBannerList(CraftBanner banner);
    CraftBanner selectBannerById(Long bannerId);
    int insertBanner(CraftBanner banner);
    int updateBanner(CraftBanner banner);
    int updateBannerStatus(CraftBanner banner);
    int deleteBannerById(Long bannerId);
    /** 已上架且在展示时间内的轮播图 */
    List<CraftBanner> selectActiveBanners(@Param("now") Date now, @Param("limit") int limit);

    List<CraftNotice> selectNoticeList(CraftNotice notice);
    CraftNotice selectNoticeById(Long noticeId);
    int insertNotice(CraftNotice notice);
    int updateNotice(CraftNotice notice);
    int updateNoticeStatus(CraftNotice notice);
    int deleteNoticeById(Long noticeId);
    /** 已上架且在展示时间内的公告 */
    List<CraftNotice> selectActiveNotices(@Param("now") Date now, @Param("limit") int limit);
}
