package com.ruoyi.framework.websocket;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.lang.NonNull;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.domain.model.WsUserPrincipal;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.framework.web.service.TokenService;
import com.ruoyi.trade.service.IOnlinePresenceService;

/**
 * STOMP 入站通道拦截器：握手阶段（CONNECT 帧）完成 JWT 鉴权，并维护在线状态。
 *
 * <p>鉴权在 <b>连接建立时</b>完成而非连上之后：CONNECT 帧解析 token → 复用 {@link TokenService} 校验 →
 * 把 {@link WsUserPrincipal}（name=userId）绑定到 STOMP 会话，后续该连接的所有帧都自带身份，
 * {@code convertAndSendToUser} 据此做点对点推送。token 无效直接抛异常拒绝连接。</p>
 *
 * <p>token 来源优先级：CONNECT 原生 header {@code Authorization}（Bearer xxx）→ 原生 header {@code token}
 * → 握手期暂存的会话属性（query 参数，见 {@link JwtHandshakeInterceptor}）。</p>
 */
@Component
public class StompAuthChannelInterceptor implements ChannelInterceptor
{
    @Autowired
    private TokenService tokenService;

    @Autowired
    private IOnlinePresenceService onlinePresenceService;

    @Override
    public Message<?> preSend(@NonNull Message<?> message, @NonNull MessageChannel channel)
    {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null)
        {
            return message;
        }

        StompCommand command = accessor.getCommand();
        if (StompCommand.CONNECT.equals(command))
        {
            String token = resolveToken(accessor);
            LoginUser loginUser = tokenService.getLoginUser(token);
            if (loginUser == null || loginUser.getUserId() == null)
            {
                throw new MessagingException("WebSocket 鉴权失败：token 无效或已过期");
            }
            accessor.setUser(new WsUserPrincipal(loginUser.getUserId(), loginUser.getUsername()));
            onlinePresenceService.markOnline(loginUser.getUserId());
        }
        else if (StompCommand.SEND.equals(command) && accessor.getUser() instanceof WsUserPrincipal)
        {
            // 客户端发消息即活跃，刷新在线 TTL（STOMP 心跳不经此拦截器，故靠 SEND 续期）
            onlinePresenceService.markOnline(((WsUserPrincipal) accessor.getUser()).getUserId());
        }
        return message;
    }

    /**
     * 按优先级解析 token：Authorization header → token header → 握手会话属性。
     */
    private String resolveToken(StompHeaderAccessor accessor)
    {
        List<String> auth = accessor.getNativeHeader("Authorization");
        if (auth != null && !auth.isEmpty() && StringUtils.isNotEmpty(auth.get(0)))
        {
            String value = auth.get(0);
            if (value.startsWith(Constants.TOKEN_PREFIX))
            {
                return value.substring(Constants.TOKEN_PREFIX.length());
            }
            return value;
        }

        List<String> plain = accessor.getNativeHeader("token");
        if (plain != null && !plain.isEmpty() && StringUtils.isNotEmpty(plain.get(0)))
        {
            return plain.get(0);
        }

        Map<String, Object> sessionAttrs = accessor.getSessionAttributes();
        if (sessionAttrs != null)
        {
            Object queryToken = sessionAttrs.get(JwtHandshakeInterceptor.ATTR_TOKEN);
            if (queryToken instanceof String && StringUtils.isNotEmpty((String) queryToken))
            {
                return (String) queryToken;
            }
        }
        return null;
    }
}
