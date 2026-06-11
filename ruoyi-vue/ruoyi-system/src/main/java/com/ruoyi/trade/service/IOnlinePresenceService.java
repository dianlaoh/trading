package com.ruoyi.trade.service;

/**
 * 移动端学生用户在线状态服务。
 *
 * <p>两种刷新来源：</p>
 * <ul>
 *   <li>REST 轮询（兜底）：每次带登录态的 {@code /app/**} 请求经 {@link #touch} 刷新 60s 心跳；</li>
 *   <li>WebSocket 长连接：建连时 {@link #markOnline} 写较长 TTL（im.online-ttl-seconds），
 *       STOMP 帧期间持续刷新，断开时 {@link #markOffline} 立即清除。</li>
 * </ul>
 * 键存在即视为在线，到期自动判离线。
 */
public interface IOnlinePresenceService
{
    /**
     * 刷新指定用户的在线心跳（重置 60s TTL）。REST 轮询兜底用。
     *
     * @param userId 学生用户ID；为 null 时忽略
     */
    void touch(Long userId);

    /**
     * 标记用户在线（WebSocket 建连 / STOMP 帧刷新），写较长 TTL。
     *
     * @param userId 学生用户ID；为 null 时忽略
     */
    void markOnline(Long userId);

    /**
     * 标记用户离线（WebSocket 断开），立即清除心跳键。
     *
     * @param userId 学生用户ID；为 null 时忽略
     */
    void markOffline(Long userId);

    /**
     * 判断指定用户当前是否在线。
     *
     * @param userId 学生用户ID
     * @return 心跳键存在返回 true
     */
    boolean isOnline(Long userId);
}
