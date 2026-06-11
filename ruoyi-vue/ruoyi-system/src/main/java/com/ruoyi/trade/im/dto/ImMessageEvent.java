package com.ruoyi.trade.im.dto;

import java.io.Serializable;

/**
 * 投递到 RabbitMQ 持久化队列的消息事件（落库阶段，恰好一次消费）。
 *
 * <p>由收到 STOMP 帧的节点据身份 + {@link ChatSendCommand} 构造；消费端据此校验 + 幂等落库 + 累加未读，
 * 再发布 {@link ImDeliveryPayload} 给各节点做推送。</p>
 */
public class ImMessageEvent implements Serializable
{
    private static final long serialVersionUID = 1L;

    private String clientMsgId;

    private Long senderId;

    private String senderUsername;

    private Long receiverId;

    private Long goodsId;

    private Long orderId;

    private String content;

    public String getClientMsgId()
    {
        return clientMsgId;
    }

    public void setClientMsgId(String clientMsgId)
    {
        this.clientMsgId = clientMsgId;
    }

    public Long getSenderId()
    {
        return senderId;
    }

    public void setSenderId(Long senderId)
    {
        this.senderId = senderId;
    }

    public String getSenderUsername()
    {
        return senderUsername;
    }

    public void setSenderUsername(String senderUsername)
    {
        this.senderUsername = senderUsername;
    }

    public Long getReceiverId()
    {
        return receiverId;
    }

    public void setReceiverId(Long receiverId)
    {
        this.receiverId = receiverId;
    }

    public Long getGoodsId()
    {
        return goodsId;
    }

    public void setGoodsId(Long goodsId)
    {
        this.goodsId = goodsId;
    }

    public Long getOrderId()
    {
        return orderId;
    }

    public void setOrderId(Long orderId)
    {
        this.orderId = orderId;
    }

    public String getContent()
    {
        return content;
    }

    public void setContent(String content)
    {
        this.content = content;
    }
}
