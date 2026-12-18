package com.ruoyi.system.service.impl;

import java.util.Date;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.CraftMessage;
import com.ruoyi.system.mapper.CraftMessageMapper;
import com.ruoyi.system.service.ICraftMessageService;

@Service
public class CraftMessageServiceImpl implements ICraftMessageService
{
    @Autowired
    private CraftMessageMapper messageMapper;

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
