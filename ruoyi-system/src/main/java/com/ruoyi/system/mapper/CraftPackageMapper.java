package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.CraftPackage;

public interface CraftPackageMapper
{
    List<CraftPackage> selectPackageList(CraftPackage pkg);
    CraftPackage selectPackageById(Long packageId);
    List<CraftPackage> selectPackageByIds(@Param("ids") List<Long> ids);
    /** 已上架、按时长匹配的套餐，按时长从短到长 */
    List<CraftPackage> selectDurationPackages(String bizType);
    /** 小程序展示：已上架套餐 */
    List<CraftPackage> selectActivePackages();
    int countDuplicateDuration(CraftPackage pkg);
    int insertPackage(CraftPackage pkg);
    int updatePackage(CraftPackage pkg);
    int deletePackageByIds(Long[] packageIds);
}
