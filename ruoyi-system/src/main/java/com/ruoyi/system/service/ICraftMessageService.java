package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.CraftMessage;

/**
 * 站内消息（PRD 7.12）。通知内容不含手机号。
 */
public interface ICraftMessageService
{
    /** 写站内消息。在业务事务内调用时随事务提交或回滚 */
    void notify(Long memberId, String type, String title, String content, String linkUrl);

    List<CraftMessage> selectMemberMessages(Long memberId, String type);
    int countUnread(Long memberId);
    void markRead(Long memberId, Long messageId);
    void markAllRead(Long memberId);
}
