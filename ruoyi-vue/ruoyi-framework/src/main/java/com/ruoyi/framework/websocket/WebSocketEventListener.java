package com.ruoyi.framework.websocket;

import java.security.Principal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import com.ruoyi.common.core.domain.model.WsUserPrincipal;
import com.ruoyi.trade.service.IOnlinePresenceService;

/**
 * WebSocket 连接生命周期监听：维护学生用户在线状态。
 *
 * <p>建连 → {@link IOnlinePresenceService#markOnline}；断开 → {@link IOnlinePresenceService#markOffline}。
 * 期间靠 {@link StompAuthChannelInterceptor} 在 SEND 帧续期，避免长连接空闲被判离线。</p>
 */
@Component
public class WebSocketEventListener
{
    private static final Logger log = LoggerFactory.getLogger(WebSocketEventListener.class);

    @Autowired
    private IOnlinePresenceService onlinePresenceService;

    @EventListener
    public void onConnected(SessionConnectedEvent event)
    {
        Long userId = userIdOf(event.getUser());
        if (userId != null)
        {
            onlinePresenceService.markOnline(userId);
            log.debug("WebSocket 连接建立，用户[{}]上线", userId);
        }
    }

    @EventListener
    public void onDisconnect(SessionDisconnectEvent event)
    {
        Principal user = StompHeaderAccessor.wrap(event.getMessage()).getUser();
        Long userId = userIdOf(user);
        if (userId != null)
        {
            onlinePresenceService.markOffline(userId);
            log.debug("WebSocket 连接断开，用户[{}]下线", userId);
        }
    }

    private Long userIdOf(Principal principal)
    {
        return principal instanceof WsUserPrincipal ? ((WsUserPrincipal) principal).getUserId() : null;
    }
}
