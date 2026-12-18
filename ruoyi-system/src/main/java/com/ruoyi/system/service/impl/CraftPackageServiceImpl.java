package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.CraftPackage;
import com.ruoyi.system.mapper.CraftPackageMapper;
import com.ruoyi.system.service.ICraftPackageService;
import com.ruoyi.system.service.ICraftRuleService;

@Service
public class CraftPackageServiceImpl implements ICraftPackageService
{
    @Autowired
    private CraftPackageMapper packageMapper;

    @Autowired
    private ICraftRuleService ruleService;

    @Override public List<CraftPackage> selectPackageList(CraftPackage pkg) { return packageMapper.selectPackageList(pkg); }
    @Override public CraftPackage selectPackageById(Long packageId) { return packageMapper.selectPackageById(packageId); }
    @Override public List<CraftPackage> selectActivePackages() { return packageMapper.selectActivePackages(); }

    @Override
    public int insertPackage(CraftPackage pkg)
    {
        validate(pkg);
        pkg.setCreateTime(new Date());
        return packageMapper.insertPackage(pkg);
    }

    @Override
    public int updatePackage(CraftPackage pkg)
    {
        if (pkg.getPackageId() == null || packageMapper.selectPackageById(pkg.getPackageId()) == null) throw new ServiceException("套餐不存在");
        validate(pkg);
        pkg.setUpdateTime(new Date());
        return packageMapper.updatePackage(pkg);
    }

    @Override
    public int deletePackageByIds(Long[] packageIds)
    {
        if (packageIds == null || packageIds.length == 0) throw new ServiceException("请选择套餐");
        // 软删除：历史消费单保存的是套餐快照，不受影响
        return packageMapper.deletePackageByIds(packageIds);
    }

    @Override
    public CraftPackage matchByDuration(String bizType, int actualMinutes)
    {
        if (actualMinutes < ruleService.getInt("craft.settle.minMinutes")) return null;
        List<CraftPackage> packages = packageMapper.selectDurationPackages(bizType);
        if (packages.isEmpty()) return null;
        int grace = ruleService.getInt("craft.settle.graceMinutes");
        for (CraftPackage pkg : packages)
        {
            if (actualMinutes <= pkg.getDurationMinutes() + grace) return pkg;
        }
        // 超过最长套餐时长 + 宽限：按最长套餐
        return packages.get(packages.size() - 1);
    }

    private void validate(CraftPackage pkg)
    {
        if (pkg == null) throw new ServiceException("套餐不能为空");
        if (pkg.getPackageName() == null || pkg.getPackageName().isBlank()) throw new ServiceException("套餐名称不能为空");
        pkg.setPackageName(pkg.getPackageName().trim());
        if (pkg.getPackageName().length() > 50) throw new ServiceException("套餐名称不能超过 50 个字符");
        if (!CraftPackage.BIZ_BEAD.equals(pkg.getBizType()) && !CraftPackage.BIZ_NAIL.equals(pkg.getBizType())) throw new ServiceException("业务类型无效");
        if (!CraftPackage.MATCH_DURATION.equals(pkg.getMatchType()) && !CraftPackage.MATCH_MANUAL.equals(pkg.getMatchType())) throw new ServiceException("匹配方式无效");
        if (CraftPackage.MATCH_DURATION.equals(pkg.getMatchType()))
        {
            if (pkg.getDurationMinutes() == null || pkg.getDurationMinutes() < 1 || pkg.getDurationMinutes() > 1440) throw new ServiceException("按时长匹配的套餐必须填写 1 到 1440 分钟的时长");
        }
        else
        {
            pkg.setDurationMinutes(null);
        }
        if (pkg.getStoredPrice() == null || pkg.getStoredPrice().compareTo(BigDecimal.ZERO) < 0 || pkg.getStoredPrice().scale() > 2) throw new ServiceException("储值价必须是不小于 0 的金额，最多两位小数");
        if (pkg.getPlatformPrice() != null && (pkg.getPlatformPrice().compareTo(BigDecimal.ZERO) < 0 || pkg.getPlatformPrice().scale() > 2)) throw new ServiceException("参考平台价必须是不小于 0 的金额，最多两位小数");
        if (pkg.getPoints() == null || pkg.getPoints() < 0) throw new ServiceException("积分必须是不小于 0 的整数");
        if (!CraftPackage.STATUS_ON.equals(pkg.getStatus()) && !CraftPackage.STATUS_OFF.equals(pkg.getStatus())) pkg.setStatus(CraftPackage.STATUS_OFF);
        if (CraftPackage.STATUS_ON.equals(pkg.getStatus()) && CraftPackage.MATCH_DURATION.equals(pkg.getMatchType()) && packageMapper.countDuplicateDuration(pkg) > 0)
        {
            throw new ServiceException("同一业务类型下已有 " + pkg.getDurationMinutes() + " 分钟的上架套餐");
        }
    }
}
