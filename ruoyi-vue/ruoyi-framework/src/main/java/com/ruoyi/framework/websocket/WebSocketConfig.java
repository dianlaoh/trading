package com.ruoyi.framework.websocket;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * 实时聊天 WebSocket + STOMP 配置。
 *
 * <p>传输层用 STOMP 内存 simple broker（节点内推送），跨节点路由与异步落库交给 RabbitMQ（见 system 模块 im 包）。
 * 客户端：握手端点 {@code /ws}；订阅 {@code /user/queue/**}；发送 {@code /app/**}。</p>
 *
 * <p>{@code im.enabled=false} 时不装配（本地无 RabbitMQ 可关，移动端自动回退 REST 轮询）。</p>
 */
@Configuration
@EnableWebSocketMessageBroker
@ConditionalOnProperty(prefix = "im", name = "enabled", havingValue = "true", matchIfMissing = true)
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer
{
    @Autowired
    private JwtHandshakeInterceptor jwtHandshakeInterceptor;

    @Autowired
    private StompAuthChannelInterceptor stompAuthChannelInterceptor;

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry)
    {
        // 不启用 SockJS：Flutter stomp_dart_client 使用原生 WebSocket
        registry.addEndpoint("/ws")
                .addInterceptors(jwtHandshakeInterceptor)
                .setAllowedOriginPatterns("*");
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry)
    {
        // 点对点用 /queue，广播预留 /topic；用户目的地前缀 /user 配合 convertAndSendToUser
        registry.enableSimpleBroker("/queue", "/topic");
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration)
    {
        // CONNECT 帧握手鉴权 + SEND 帧在线续期
        registration.interceptors(stompAuthChannelInterceptor);
    }
}
