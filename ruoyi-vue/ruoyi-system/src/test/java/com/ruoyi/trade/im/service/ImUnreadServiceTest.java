package com.ruoyi.trade.im.service;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.trade.mapper.TrTradeMessageMapper;

/**
 * 实时聊天未读数缓存单测。
 *
 */
@ExtendWith(MockitoExtension.class)
class ImUnreadServiceTest
{
    /** im_unread:1 */
    private static final String KEY = "im_unread:1";

    @Mock private RedisCache redisCache;
    @Mock private TrTradeMessageMapper trTradeMessageMapper;

    @InjectMocks
    private ImUnreadService service;

    @Test
    void onNewMessageShouldIncrementAndReturnTotal()
    {
        when(redisCache.hasKey(KEY)).thenReturn(true); // 已 seed，跳过 reseed
        when(redisCache.getCacheMapValue(KEY, "2:100")).thenReturn(2);
        when(redisCache.getCacheMap(KEY)).thenReturn(Map.of("2:100", 3, "5:0", 1));

        long total = service.onNewMessage(1L, 2L, 100L);

        verify(redisCache).setCacheMapValue(KEY, "2:100", 3); // 2 → 3
        Assertions.assertEquals(4L, total);
    }

    @Test
    void totalShouldSumHashValues()
    {
        when(redisCache.hasKey(KEY)).thenReturn(true);
        when(redisCache.getCacheMap(KEY)).thenReturn(Map.of("2:100", 3, "5:0", 2));

        Assertions.assertEquals(5L, service.total(1L));
    }

    @Test
    void onReadConversationShouldClearField()
    {
        when(redisCache.hasKey(KEY)).thenReturn(true);
        when(redisCache.getCacheMap(KEY)).thenReturn(Collections.emptyMap());

        long total = service.onReadConversation(1L, 2L, 100L);

        verify(redisCache).deleteCacheMapValue(KEY, "2:100");
        Assertions.assertEquals(0L, total);
    }

    @Test
    void reseedShouldRebuildFromDb()
    {
        Map<String, Object> group = new HashMap<>();
        group.put("peer_id", 2L);
        group.put("goods_id", 100L);
        group.put("cnt", 3);
        when(trTradeMessageMapper.selectUnreadGroups(1L)).thenReturn(List.of(group));

        service.reseed(1L);

        verify(redisCache).deleteObject(KEY);
        verify(redisCache).setCacheMapValue(KEY, "2:100", 3);
    }

    @Test
    void totalShouldSeedFromDbWhenCacheMissing()
    {
        when(redisCache.hasKey(KEY)).thenReturn(false); // 未 seed → 触发 reseed
        when(trTradeMessageMapper.selectUnreadGroups(1L)).thenReturn(Collections.emptyList());
        when(redisCache.getCacheMap(KEY)).thenReturn(Collections.emptyMap());

        long total = service.total(1L);

        verify(redisCache).deleteObject(KEY); // reseed 执行过
        Assertions.assertEquals(0L, total);
    }
}
