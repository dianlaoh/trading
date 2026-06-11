package com.ruoyi.trade.im.controller;

import java.security.Principal;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import com.ruoyi.common.core.domain.model.WsUserPrincipal;
import com.ruoyi.trade.im.dto.AckCommand;
import com.ruoyi.trade.im.dto.ChatSendCommand;
import com.ruoyi.trade.im.dto.ImMessageEvent;
import com.ruoyi.trade.im.dto.ReadCommand;
import com.ruoyi.trade.im.mq.ImMessageProducer;
import com.ruoyi.trade.im.service.ImUnreadService;
import com.ruoyi.trade.service.IAppMessageService;

/**
 * 实时聊天 STOMP 控制器：处理客户端发来的 {@code SEND /app/**} 帧。
 *
 * <ul>
 *   <li>{@code /app/chat}：发消息 → 据 CONNECT 帧身份构造事件 → 投递 MQ 落库段（控制器只入队即返回，落库 + 推送异步进行）。</li>
 *   <li>{@code /app/ack}：应用层送达确认 → 标记 deliver_status=1。</li>
 *   <li>{@code /app/read}：会话已读 → 标记已读 + 清未读缓存 + 推自己最新未读 + 给对方推已读回执。</li>
 * </ul>
 */
@Controller
@ConditionalOnProperty(prefix = "im", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ChatStompController
{
    private static final Logger log = LoggerFactory.getLogger(ChatStompController.class);

    private static final String DEST_UNREAD = "/queue/unread";
    private static final String DEST_READ = "/queue/read";

    @Autowired
    private ImMessageProducer producer;

    @Autowired
    private IAppMessageService appMessageService;

    @Autowired
    private ImUnreadService imUnreadService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/chat")
    public void chat(@Payload ChatSendCommand command, Principal principal)
    {
        WsUserPrincipal me = principalOf(principal);
        if (me == null)
        {
            return;
        }
        ImMessageEvent event = new ImMessageEvent();
        event.setClientMsgId(command.getClientMsgId());
        event.setSenderId(me.getUserId());
        event.setSenderUsername(me.getUsername());
        event.setReceiverId(command.getReceiverId());
        event.setGoodsId(command.getGoodsId());
        event.setOrderId(command.getOrderId());
        event.setContent(command.getContent());
        producer.publishPersist(event);
    }

    @MessageMapping("/ack")
    public void ack(@Payload AckCommand command, Principal principal)
    {
        WsUserPrincipal me = principalOf(principal);
        if (me == null || command.getMessageId() == null)
        {
            return;
        }
        appMessageService.markDelivered(command.getMessageId(), me.getUserId());
    }

    @MessageMapping("/read")
    public void read(@Payload ReadCommand command, Principal principal)
    {
        WsUserPrincipal me = principalOf(principal);
        if (me == null || command.getPeerId() == null || command.getGoodsId() == null)
        {
            return;
        }
        // 标记 DB 已读 + 清未读缓存
        appMessageService.markConversationRead(me.getUserId(), me.getUsername(), command.getPeerId(), command.getGoodsId());
        long total = imUnreadService.onReadConversation(me.getUserId(), command.getPeerId(), command.getGoodsId());
        // 推自己最新未读总数（多端同步角标）
        messagingTemplate.convertAndSendToUser(String.valueOf(me.getUserId()), DEST_UNREAD, Map.of("total", total));
        // 给对方推已读回执（对方据此把自己发出的消息标记为「已读」）
        messagingTemplate.convertAndSendToUser(String.valueOf(command.getPeerId()), DEST_READ,
                Map.of("readerId", me.getUserId(), "goodsId", command.getGoodsId()));
    }

    private WsUserPrincipal principalOf(Principal principal)
    {
        if (principal instanceof WsUserPrincipal)
        {
            return (WsUserPrincipal) principal;
        }
        log.warn("STOMP 帧缺少有效身份，已忽略");
        return null;
    }
}
