package com.ruoyi.system.service;

import java.util.Date;
import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.CraftBounty;
import com.ruoyi.system.domain.CraftBountyAppeal;

/**
 * 拼豆悬赏（PRD 7.7）。所有状态只能按服务端定义的流转执行，每个迁移都用「当前状态 = 预期状态」条件更新。
 */
public interface ICraftBountyService
{
    // ---- 会员端 ----
    CraftBounty publish(Long memberId, CraftBounty draft);
    /** 被驳回后修改并重新提交审核（重新冻结积分并回到 REVIEWING） */
    CraftBounty resubmit(Long memberId, Long bountyId, CraftBounty draft);
    /** 制作中超过截止时间+宽限期仍未寄存成品：发布人一键收回解约并退回全额积分 */
    void reclaimOverdue(Long memberId, Long bountyId);
    /** 悬赏双方站内留言（仅发布人和接单人可用，拦截联系方式并做内容安全检测） */
    void addComment(Long memberId, Long bountyId, String content, String images);
    List<CraftBounty> hall(CraftBounty query, String sort, Integer minReward, Integer maxReward);
    List<CraftBounty> mine(Long memberId, String role, String status);
    /** 详情：悬赏、申请、进度、寄存、申诉、评价；按查看人身份过滤可见内容 */
    Map<String, Object> detail(Long bountyId, Long viewerId);
    void cancel(Long memberId, Long bountyId);
    void apply(Long memberId, Long bountyId, String note);
    void withdrawApply(Long memberId, Long bountyId);
    void select(Long memberId, Long bountyId, Long takerId);
    void start(Long memberId, Long bountyId);
    void abandon(Long memberId, Long bountyId);
    /** 已选定接单人、未开始时协商取消：一方发起，另一方同意后取消并退回积分 */
    void requestCancel(Long memberId, Long bountyId);
    void addProgress(Long memberId, Long bountyId, String images, Integer percent, String note);
    /** 发布人申请延期，接单人同意后生效 */
    void requestExtend(Long memberId, Long bountyId, Date newDeadline);
    void agreeExtend(Long memberId, Long bountyId);
    /** 发布人线上确认验收 */
    void accept(Long memberId, Long bountyId);
    void appeal(Long memberId, Long bountyId, String type, String content, String images);
    void addEvidence(Long memberId, Long bountyId, String content, String images);
    void review(Long memberId, Long bountyId, int stars, String tags);

    // ---- 门店端 ----
    List<CraftBounty> selectBountyList(CraftBounty query);
    void approve(Long bountyId, String operator);
    void reject(Long bountyId, String reason, String operator);
    void forceClose(Long bountyId, String reason, String operator);
    /** 寄存登记：kind = PRODUCT_IN 成品寄存 / PRODUCT_OUT 当面验收交付 / MATERIAL_IN 材料寄存 / MATERIAL_OUT 材料领取 */
    void deposit(Long bountyId, String kind, Long memberId, String images, String remark, String operator);
    /** 当面验收不通过：由发布人原因进入申诉 */
    void rejectOnSite(Long bountyId, Long memberId, String reason, String operator);
    List<CraftBountyAppeal> selectAppealList(CraftBountyAppeal query);
    /** 仲裁：result = CONTINUE / EXTEND / REFUND / PAY / SPLIT */
    void arbitrate(Long appealId, String result, String faultParty, Integer takerPoints, Date newDeadline, String reason, String operator);

    // ---- 定时任务 ----
    int expire(Date now);
    int autoConfirm(Date now);
    /** 单个悬赏过期处理（独立事务），供 expire 循环调用 */
    int expireOne(Long bountyId, Date now);
    /** 单个悬赏自动确认（独立事务），供 autoConfirm 循环调用 */
    int autoConfirmOne(Long bountyId, Date before);

    /** 制作中的悬赏超过截止时间还没有寄存到店：站内消息提醒发布人和接单人，每个截止时间只提醒一次（PRD 7.7.4）。返回提醒的悬赏数 */
    int remindOverdue(Date now);

    int remindOverdueOne(Long bountyId, Date now);
}
