package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.CraftMessage;

/**
 * 站内消息与微信订阅消息（PRD 7.12）。通知内容不含手机号。
 */
public interface ICraftMessageService
{
    String SCENE_SETTLE = "SETTLE";
    String SCENE_RECHARGE = "RECHARGE";
    String SCENE_WITHDRAW = "WITHDRAW";
    String SCENE_BOUNTY_TAKEN = "BOUNTY_TAKEN";
    String SCENE_BOUNTY_ACCEPTING = "BOUNTY_ACCEPTING";
    String SCENE_BOUNTY_DONE = "BOUNTY_DONE";
    String SCENE_BOUNTY_OVERDUE = "BOUNTY_OVERDUE";
    String SCENE_EXCHANGE_EXPIRE = "EXCHANGE_EXPIRE";

    /** 写站内消息。在业务事务内调用时随事务提交或回滚 */
    void notify(Long memberId, String type, String title, String content, String linkUrl);

    /** 异步发微信订阅消息。在事务提交后执行，未授权或失败时静默放弃，不影响业务 */
    void subscribe(Long memberId, String scene, String page, Map<String, String> values);

    List<CraftMessage> selectMemberMessages(Long memberId, String type);
    int countUnread(Long memberId);
    void markRead(Long memberId, Long messageId);
    void markAllRead(Long memberId);
}
