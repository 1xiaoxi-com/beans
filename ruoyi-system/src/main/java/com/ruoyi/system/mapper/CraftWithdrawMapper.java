package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.CraftAgreement;
import com.ruoyi.system.domain.CraftWithdraw;
import com.ruoyi.system.domain.CraftWithdrawItem;

public interface CraftWithdrawMapper
{
    int insertWithdraw(CraftWithdraw withdraw);
    CraftWithdraw selectWithdrawById(Long withdrawId);
    CraftWithdraw selectWithdrawForUpdate(Long withdrawId);
    List<CraftWithdraw> selectWithdrawList(CraftWithdraw withdraw);
    int countOpenByMember(Long memberId);
    int updateApproved(CraftWithdraw withdraw);
    int updateRejected(@Param("withdrawId") Long withdrawId, @Param("reviewBy") String reviewBy, @Param("reviewTime") Date reviewTime, @Param("reason") String reason);
    int updateCancelled(@Param("withdrawId") Long withdrawId, @Param("completeTime") Date completeTime);
    int updateCompleted(@Param("withdrawId") Long withdrawId, @Param("completeTime") Date completeTime);

    int insertItem(CraftWithdrawItem item);
    List<CraftWithdrawItem> selectItems(Long withdrawId);
    CraftWithdrawItem selectItemForUpdate(Long itemId);
    int updateItem(CraftWithdrawItem item);
    int countUnfinishedItems(Long withdrawId);
    /** 退款回调、补查按退款单号定位明细，加行锁 */
    CraftWithdrawItem selectItemByRefundNoForUpdate(String refundNo);
    /** 待处理或失败的原路退款明细 → 退款中，同时写入退款单号；状态不符时返回 0 */
    int markRefunding(@Param("itemId") Long itemId, @Param("refundNo") String refundNo, @Param("now") Date now);
    /** 退款中 → 已到账或失败，只有退款中的明细才会被更新 */
    int updateRefundResult(@Param("itemId") Long itemId, @Param("status") String status, @Param("failReason") String failReason, @Param("now") Date now);
    /** 进入退款中早于 before 的明细，用于补查退款结果 */
    List<CraftWithdrawItem> selectProcessingItems(Date before);

    List<CraftAgreement> selectAgreements();
    CraftAgreement selectAgreement(String code);
    int updateAgreement(CraftAgreement agreement);
}
