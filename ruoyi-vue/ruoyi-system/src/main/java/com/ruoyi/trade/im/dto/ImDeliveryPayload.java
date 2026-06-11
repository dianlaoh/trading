package com.ruoyi.trade.im.dto;

import java.io.Serializable;

/**
 * 落库后发布到 RabbitMQ 广播交换机的投递报文（推送阶段，每个节点都消费）。
 *
 * <p>每个节点收到后只把消息推给「连在本节点」的收件人 / 发送人；未读总数已在落库阶段算好随报文携带，
 * 避免每节点重复读 Redis。</p>
 */
public class ImDeliveryPayload implements Serializable
{
    private static final long serialVersionUID = 1L;

    private Long messageId;

    private String clientMsgId;

    private Long senderId;

    private Long receiverId;

    private Long goodsId;

    private Long orderId;

    private String content;

    /** 发送时间，格式化为 yyyy-MM-dd HH:mm:ss，与 REST AppMessageVo 对齐 */
    private String createTime;

    /** 收件人落库后的未读消息总数（供未读角标推送） */
    private long receiverUnreadTotal;

    public Long getMessageId()
    {
        return messageId;
    }

    public void setMessageId(Long messageId)
    {
        this.messageId = messageId;
    }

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

    public String getCreateTime()
    {
        return createTime;
    }

    public void setCreateTime(String createTime)
    {
        this.createTime = createTime;
    }

    public long getReceiverUnreadTotal()
    {
        return receiverUnreadTotal;
    }

    public void setReceiverUnreadTotal(long receiverUnreadTotal)
    {
        this.receiverUnreadTotal = receiverUnreadTotal;
    }
}
