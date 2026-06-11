package com.ruoyi.trade.im.mq;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.trade.domain.TrTradeMessage;
import com.ruoyi.trade.domain.dto.AppMessageSendDto;
import com.ruoyi.trade.im.config.RabbitMqImConfig;
import com.ruoyi.trade.im.dto.ImDeliveryPayload;
import com.ruoyi.trade.im.dto.ImMessageEvent;
import com.ruoyi.trade.im.service.ImUnreadService;
import com.ruoyi.trade.service.IAppMessageService;
import com.rabbitmq.client.Channel;

/**
 * 实时聊天 MQ 消费者（两段式）。
 *
 * <ul>
 *   <li><b>落库段</b> {@link #onPersist}：竞争消费持久化队列，幂等落库 + 累加未读，恰好一次。
 *       手动 ACK——落库成功才确认；瞬时异常 nack 重投保证「不丢」，校验类异常丢弃避免死循环。</li>
 *   <li><b>推送段</b> {@link #onDelivery}：每节点各自的匿名队列都消费，只推给连在本节点的收件人 / 发送人。</li>
 * </ul>
 */
@Component
@ConditionalOnProperty(prefix = "im", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ImMessageConsumer
{
    private static final Logger log = LoggerFactory.getLogger(ImMessageConsumer.class);

    /** 用户目的地（点对点）：客户端订阅 /user/queue/messages 等 */
    private static final String DEST_MESSAGES = "/queue/messages";
    private static final String DEST_UNREAD = "/queue/unread";
    private static final String DEST_ACK = "/queue/ack";

    @Autowired
    private IAppMessageService appMessageService;

    @Autowired
    private ImUnreadService imUnreadService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Autowired
    private ImMessageProducer producer;

    /**
     * 落库段：竞争消费，幂等落库 + 累加未读，再广播投递报文。
     */
    @RabbitListener(queues = RabbitMqImConfig.PERSIST_QUEUE, containerFactory = "rabbitListenerContainerFactory")
    public void onPersist(ImMessageEvent event, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException
    {
        try
        {
            AppMessageSendDto dto = new AppMessageSendDto();
            dto.setReceiverId(event.getReceiverId());
            dto.setGoodsId(event.getGoodsId());
            dto.setOrderId(event.getOrderId());
            dto.setContent(event.getContent());

            // 幂等落库（client_msg_id 唯一索引去重）
            TrTradeMessage saved = appMessageService.saveIncomingMessage(
                    event.getSenderId(), event.getSenderUsername(), dto, event.getClientMsgId());

            // 累加收件人未读（落库段单并发，无竞态），拿到落库后的总数
            long unreadTotal = imUnreadService.onNewMessage(
                    saved.getReceiverId(), saved.getSenderId(), saved.getGoodsId());

            producer.publishDelivery(toDeliveryPayload(saved, unreadTotal));
            channel.basicAck(deliveryTag, false);
        }
        catch (ServiceException e)
        {
            // 校验失败（对方/商品不存在等）：确定性错误，丢弃避免无限重投
            log.warn("私信落库校验失败，丢弃消息：clientMsgId={}, reason={}", event.getClientMsgId(), e.getMessage());
            channel.basicAck(deliveryTag, false);
        }
        catch (Exception e)
        {
            // 瞬时异常（如 DB 不可用）：重投，保证不丢
            log.error("私信落库失败，重新入队：clientMsgId={}", event.getClientMsgId(), e);
            channel.basicNack(deliveryTag, false, true);
        }
    }

    /**
     * 推送段：每个节点都收到，只推给连在本节点的会话（convertAndSendToUser 对不在本节点的用户为 no-op）。
     */
    @RabbitListener(queues = "#{imDeliveryQueue.name}", containerFactory = "rabbitListenerContainerFactory")
    public void onDelivery(ImDeliveryPayload payload, Channel channel,
                           @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException
    {
        try
        {
            String receiver = String.valueOf(payload.getReceiverId());
            String sender = String.valueOf(payload.getSenderId());

            // 推消息给收件人（mine=false）
            messagingTemplate.convertAndSendToUser(receiver, DEST_MESSAGES, toMessagePush(payload));
            // 推未读总数给收件人
            messagingTemplate.convertAndSendToUser(receiver, DEST_UNREAD, Map.of("total", payload.getReceiverUnreadTotal()));
            // 推送达回执给发送人（clientMsgId -> 服务端 messageId 回填）
            messagingTemplate.convertAndSendToUser(sender, DEST_ACK, toAck(payload));
        }
        catch (Exception e)
        {
            // 推送失败不重投：消息已落库，客户端重连后走 REST 补拉即可
            log.warn("私信推送失败（已落库，离线可补拉）：messageId={}", payload.getMessageId(), e);
        }
        finally
        {
            channel.basicAck(deliveryTag, false);
        }
    }

    private ImDeliveryPayload toDeliveryPayload(TrTradeMessage saved, long unreadTotal)
    {
        ImDeliveryPayload p = new ImDeliveryPayload();
        p.setMessageId(saved.getMessageId());
        p.setClientMsgId(saved.getClientMsgId());
        p.setSenderId(saved.getSenderId());
        p.setReceiverId(saved.getReceiverId());
        p.setGoodsId(saved.getGoodsId());
        p.setOrderId(saved.getOrderId());
        p.setContent(saved.getContent());
        p.setCreateTime(DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD_HH_MM_SS, saved.getCreateTime()));
        p.setReceiverUnreadTotal(unreadTotal);
        return p;
    }

    /** 推给收件人的消息体，字段与 REST {@code AppMessageVo} 对齐，便于前端复用解析 */
    private Map<String, Object> toMessagePush(ImDeliveryPayload p)
    {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("messageId", p.getMessageId());
        m.put("senderId", p.getSenderId());
        m.put("receiverId", p.getReceiverId());
        m.put("goodsId", p.getGoodsId());
        m.put("orderId", p.getOrderId());
        m.put("content", p.getContent());
        m.put("clientMsgId", p.getClientMsgId());
        m.put("readStatus", "0");
        m.put("createTime", p.getCreateTime());
        m.put("mine", false);
        return m;
    }

    private Map<String, Object> toAck(ImDeliveryPayload p)
    {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("status", "ok");
        m.put("clientMsgId", p.getClientMsgId());
        m.put("messageId", p.getMessageId());
        m.put("createTime", p.getCreateTime());
        return m;
    }
}
