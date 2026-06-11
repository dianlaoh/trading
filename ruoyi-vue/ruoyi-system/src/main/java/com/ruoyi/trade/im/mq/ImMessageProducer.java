package com.ruoyi.trade.im.mq;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import com.ruoyi.trade.im.config.RabbitMqImConfig;
import com.ruoyi.trade.im.dto.ImDeliveryPayload;
import com.ruoyi.trade.im.dto.ImMessageEvent;

/**
 * 实时聊天 MQ 生产者。
 *
 * <p>{@link #publishPersist} 投递到持久化队列（落库段）；{@link #publishDelivery} 广播到 fanout（推送段）。</p>
 */
@Component
@ConditionalOnProperty(prefix = "im", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ImMessageProducer
{
    @Autowired
    private RabbitTemplate rabbitTemplate;

    /** 投递到持久化队列：经默认交换机按队列名路由，竞争消费恰好一次落库 */
    public void publishPersist(ImMessageEvent event)
    {
        rabbitTemplate.convertAndSend(RabbitMqImConfig.PERSIST_QUEUE, event);
    }

    /** 广播投递报文：fanout 忽略 routingKey，每个节点各自的匿名队列都会收到 */
    public void publishDelivery(ImDeliveryPayload payload)
    {
        rabbitTemplate.convertAndSend(RabbitMqImConfig.DELIVERY_EXCHANGE, "", payload);
    }
}
