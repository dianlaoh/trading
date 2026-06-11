package com.ruoyi.common.core.domain.model;

import java.security.Principal;

/**
 * WebSocket 连接所属用户身份（实时聊天）。
 *
 * <p>放在 common 模块，供 framework（握手鉴权绑定）与 system（STOMP 控制器读取身份）共用。
 * {@link #getName()} 返回学生用户ID字符串，作为 STOMP 用户目的地（{@code /user/{userId}/queue/...}）的路由键，
 * 使 {@code convertAndSendToUser(userId, ...)} 能精确推送到该用户的会话。</p>
 */
public class WsUserPrincipal implements Principal
{
    private final Long userId;

    private final String username;

    public WsUserPrincipal(Long userId, String username)
    {
        this.userId = userId;
        this.username = username;
    }

    @Override
    public String getName()
    {
        return String.valueOf(userId);
    }

    public Long getUserId()
    {
        return userId;
    }

    public String getUsername()
    {
        return username;
    }
}
