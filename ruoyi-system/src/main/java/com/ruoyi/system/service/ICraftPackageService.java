package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.CraftPackage;

public interface ICraftPackageService
{
    List<CraftPackage> selectPackageList(CraftPackage pkg);
    CraftPackage selectPackageById(Long packageId);
    List<CraftPackage> selectActivePackages();
    int insertPackage(CraftPackage pkg);
    int updatePackage(CraftPackage pkg);
    int deletePackageByIds(Long[] packageIds);

    /**
     * 按实际时长匹配拼豆套餐（PRD 7.4.3）。低于最短计分时长或没有可用套餐时返回 null。
     */
    CraftPackage matchByDuration(String bizType, int actualMinutes);
}
