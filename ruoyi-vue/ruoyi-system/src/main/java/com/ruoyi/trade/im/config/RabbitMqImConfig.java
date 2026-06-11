package com.ruoyi.trade.im.config;

import org.springframework.amqp.core.AnonymousQueue;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 实时聊天 RabbitMQ 拓扑（两段式，保证多节点下「恰好一次落库 + 每节点本地推送」）。
 *
 * <p><b>落库段</b>：所有节点竞争消费同一持久化队列 {@link #PERSIST_QUEUE}，每条消息只被一个节点落库 + 累加未读，
 * 避免重复副作用；手动 ACK，先落库再确认，保证「不丢」。</p>
 *
 * <p><b>推送段</b>：落库节点把投递报文发到广播交换机 {@link #DELIVERY_EXCHANGE}，每个节点各绑一个匿名自动删除队列、
 * 都收到该报文，只推给「连在本节点」的收件人 / 发送人；连在别处的由别的节点推，连不上的留库离线。</p>
 *
 * <p>{@code im.enabled=false} 时不装配。</p>
 */
@Configuration
@ConditionalOnProperty(prefix = "im", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RabbitMqImConfig
{
    /** 持久化队列：竞争消费，落库恰好一次 */
    public static final String PERSIST_QUEUE = "im.message.persist";

    /** 广播交换机：每节点各绑一队列，做本地推送路由 */
    public static final String DELIVERY_EXCHANGE = "im.delivery.fanout";

    @Bean
    public Queue imPersistQueue()
    {
        // 持久化，broker 重启不丢；消费失败可重投
        return QueueBuilder.durable(PERSIST_QUEUE).build();
    }

    @Bean
    public FanoutExchange imDeliveryExchange()
    {
        return new FanoutExchange(DELIVERY_EXCHANGE, true, false);
    }

    /** 每个应用实例一个匿名、自动删除队列（实例下线即清理） */
    @Bean
    public AnonymousQueue imDeliveryQueue()
    {
        return new AnonymousQueue();
    }

    @Bean
    public Binding imDeliveryBinding(AnonymousQueue imDeliveryQueue, FanoutExchange imDeliveryExchange)
    {
        return BindingBuilder.bind(imDeliveryQueue).to(imDeliveryExchange);
    }

    /** JSON 序列化：生产者写、消费者读统一用它（携带类型头自动反序列化为对应 DTO） */
    @Bean
    public MessageConverter imJsonMessageConverter()
    {
        return new Jackson2JsonMessageConverter();
    }
}
