package com.ruoyi.web.controller.app;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.framework.security.context.AppMemberContextHolder;
import com.ruoyi.system.domain.CraftMessage;
import com.ruoyi.system.service.ICraftMessageService;

/**
 * 小程序消息中心（PRD 7.12、7.11）：站内消息、未读数、已读。
 */
@RestController
@RequestMapping("/app/message")
public class AppMessageController extends BaseController
{
    @Autowired
    private ICraftMessageService messageService;

    /** 未读数，「我的」显示未读数 */
    @GetMapping("/unread")
    public AjaxResult unread() { return success(Map.of("unread", messageService.countUnread(AppMemberContextHolder.getMemberId()))); }

    /** type 可选：BALANCE 余额 / POINTS 积分 / REBATE 返利 / BOUNTY 悬赏 / EXCHANGE 兑换 */
    @GetMapping("/list")
    public TableDataInfo list(String type)
    {
        Long memberId = AppMemberContextHolder.getMemberId();
        startPage();
        List<CraftMessage> list = messageService.selectMemberMessages(memberId, type);
        TableDataInfo table = getDataTable(list);
        table.setRows(list.stream().map(m -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", m.getMessageId());
            item.put("type", m.getType());
            item.put("title", m.getTitle());
            item.put("content", m.getContent());
            item.put("linkUrl", m.getLinkUrl());
            item.put("read", Boolean.TRUE.equals(m.getReadFlag()));
            item.put("time", m.getCreateTime());
            return item;
        }).toList());
        return table;
    }

    @PostMapping("/{messageId}/read")
    public AjaxResult read(@PathVariable Long messageId)
    {
        messageService.markRead(AppMemberContextHolder.getMemberId(), messageId);
        return success();
    }

    @PostMapping("/readAll")
    public AjaxResult readAll()
    {
        messageService.markAllRead(AppMemberContextHolder.getMemberId());
        return success();
    }
}
