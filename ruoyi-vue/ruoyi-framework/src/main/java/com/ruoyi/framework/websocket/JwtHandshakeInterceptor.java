package com.ruoyi.framework.websocket;

import java.util.Map;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * WebSocket 握手拦截器：把 URL query 中的 {@code token} 透传到 STOMP 会话属性，
 * 供后续 {@link StompAuthChannelInterceptor} 在 CONNECT 帧阶段鉴权。
 *
 * <p>之所以同时支持 query 与 STOMP header 两种 token 来源：部分反向代理 / 客户端不便携带自定义 header，
 * 用 {@code ws://host/ws?token=xxx} 更稳。真正的校验放在 CONNECT 帧（见 {@link StompAuthChannelInterceptor}）。</p>
 */
@Component
public class JwtHandshakeInterceptor implements HandshakeInterceptor
{
    /** 会话属性键：握手期暂存的 token，CONNECT 帧鉴权时读取 */
    public static final String ATTR_TOKEN = "WS_HANDSHAKE_TOKEN";

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes)
    {
        String token = UriComponentsBuilder.fromUri(request.getURI())
                .build()
                .getQueryParams()
                .getFirst("token");
        if (token != null && !token.isEmpty())
        {
            attributes.put(ATTR_TOKEN, token);
        }
        // 始终放行握手；token 缺失 / 无效在 CONNECT 帧阶段拒绝，便于回传明确错误
        return true;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                              WebSocketHandler wsHandler, Exception exception)
    {
        // no-op
    }
}
