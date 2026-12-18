package com.ruoyi.system.service.impl;

import java.util.Date;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.CraftMember;
import com.ruoyi.system.domain.CraftMessage;
import com.ruoyi.system.mapper.CraftMemberMapper;
import com.ruoyi.system.mapper.CraftMessageMapper;
import com.ruoyi.system.service.ICraftMessageService;
import com.ruoyi.system.service.ICraftSubscribeSender;

@Service
public class CraftMessageServiceImpl implements ICraftMessageService
{
    private static final Logger log = LoggerFactory.getLogger(CraftMessageServiceImpl.class);

    @Autowired
    private CraftMessageMapper messageMapper;

    @Autowired
    private CraftMemberMapper memberMapper;

    @Autowired
    private ICraftSubscribeSender subscribeSender;

    @Autowired
    @Qualifier("threadPoolTaskExecutor")
    private ThreadPoolTaskExecutor executor;

    @Override
    public void notify(Long memberId, String type, String title, String content, String linkUrl)
    {
        if (memberId == null || title == null) return;
        CraftMessage message = new CraftMessage();
        message.setMemberId(memberId);
        message.setType(type);
        message.setTitle(cut(title, 50));
        message.setContent(cut(content == null ? "" : content, 300));
        message.setLinkUrl(linkUrl == null ? "" : linkUrl);
        message.setCreateTime(new Date());
        messageMapper.insertMessage(message);
    }

    @Override
    public void subscribe(Long memberId, String scene, String page, Map<String, String> values)
    {
        if (memberId == null) return;
        Runnable task = () -> {
            try
            {
                CraftMember member = memberMapper.selectMemberById(memberId);
                if (member == null || member.getOpenid() == null || member.getOpenid().isEmpty()) return;
                subscribeSender.send(member.getOpenid(), scene, page, values);
            }
            catch (Exception e)
            {
                // 订阅消息发送失败不影响业务流程（PRD 7.12）
                log.warn("订阅消息发送失败 scene={} memberId={}: {}", scene, memberId, e.getMessage());
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive())
        {
            // 业务回滚时不发送
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization()
            {
                @Override
                public void afterCommit() { executor.execute(task); }
            });
        }
        else
        {
            executor.execute(task);
        }
    }

    @Override
    public List<CraftMessage> selectMemberMessages(Long memberId, String type) { return messageMapper.selectMemberMessages(memberId, type); }

    @Override
    public int countUnread(Long memberId) { return messageMapper.countUnread(memberId); }

    @Override
    public void markRead(Long memberId, Long messageId)
    {
        if (messageId == null) throw new ServiceException("消息不存在");
        messageMapper.markRead(memberId, messageId);
    }

    @Override
    public void markAllRead(Long memberId) { messageMapper.markAllRead(memberId); }

    private static String cut(String value, int max) { return value.length() > max ? value.substring(0, max) : value; }
}
