package com.ruoyi.trade.im.service;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.trade.mapper.TrTradeMessageMapper;

/**
 * 实时聊天未读数缓存（Redis Hash：{@code im_unread:userId} → {peerId:goodsId → 未读条数}）。
 *
 * <p>升级后未读角标不再轮询 DB count：新消息落库时 {@link #onNewMessage} 自增、推送顺带带上总数；
 * 读会话时 {@link #onReadConversation} 清零该会话。缓存按需从 DB seed（{@link #ensureSeeded}），
 * 且每次 WebSocket 重连可由调用方触发 {@link #reseed} 兜底校正，避免长期漂移。</p>
 *
 * <p>落库段消费者并发为 1（见 application.yml），故「读-改-写」自增无竞态。</p>
 */
@Service
public class ImUnreadService
{
    @Autowired
    private RedisCache redisCache;

    @Autowired
    private TrTradeMessageMapper trTradeMessageMapper;

    /**
     * 收到一条发给 receiver 的新消息：对应会话未读 +1。
     *
     * @param receiverId 收件人
     * @param peerId     对方（即发送人）
     * @param goodsId    会话商品ID
     * @return receiver 的未读总数（自增后）
     */
    public long onNewMessage(Long receiverId, Long peerId, Long goodsId)
    {
        ensureSeeded(receiverId);
        String key = key(receiverId);
        String field = field(peerId, goodsId);
        int current = toInt(redisCache.getCacheMapValue(key, field));
        redisCache.setCacheMapValue(key, field, current + 1);
        return total(receiverId);
    }

    /**
     * 用户读了与 peer 关于某商品的会话：该会话未读清零。
     *
     * @return 清零后的未读总数
     */
    public long onReadConversation(Long userId, Long peerId, Long goodsId)
    {
        ensureSeeded(userId);
        redisCache.deleteCacheMapValue(key(userId), field(peerId, goodsId));
        return total(userId);
    }

    /**
     * 用户当前未读总数（Hash 各会话累加）。
     */
    public long total(Long userId)
    {
        if (userId == null)
        {
            return 0L;
        }
        ensureSeeded(userId);
        Map<String, Object> map = redisCache.getCacheMap(key(userId));
        if (map == null || map.isEmpty())
        {
            return 0L;
        }
        long sum = 0L;
        for (Object v : map.values())
        {
            sum += toInt(v);
        }
        return sum;
    }

    /**
     * 从 DB 重建未读缓存（WebSocket 重连兜底校正用）。
     */
    public void reseed(Long userId)
    {
        if (userId == null)
        {
            return;
        }
        String key = key(userId);
        redisCache.deleteObject(key);
        List<Map<String, Object>> groups = trTradeMessageMapper.selectUnreadGroups(userId);
        if (groups != null)
        {
            for (Map<String, Object> g : groups)
            {
                Long peerId = toLong(g.get("peer_id"));
                Long goodsId = toLong(g.get("goods_id"));
                int cnt = toInt(g.get("cnt"));
                if (peerId != null && cnt > 0)
                {
                    redisCache.setCacheMapValue(key, field(peerId, goodsId), cnt);
                }
            }
        }
    }

    /** 缓存不存在时从 DB seed 一次，保证与库一致 */
    private void ensureSeeded(Long userId)
    {
        if (userId != null && !Boolean.TRUE.equals(redisCache.hasKey(key(userId))))
        {
            reseed(userId);
        }
    }

    private String key(Long userId)
    {
        return CacheConstants.IM_UNREAD_KEY + userId;
    }

    private String field(Long peerId, Long goodsId)
    {
        return peerId + ":" + (goodsId == null ? 0 : goodsId);
    }

    private int toInt(Object v)
    {
        return v instanceof Number ? ((Number) v).intValue() : 0;
    }

    private Long toLong(Object v)
    {
        return v instanceof Number ? ((Number) v).longValue() : null;
    }
}
