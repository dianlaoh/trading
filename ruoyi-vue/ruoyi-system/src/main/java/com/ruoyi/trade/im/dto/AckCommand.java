package com.ruoyi.trade.im.dto;

/**
 * 客户端经 STOMP {@code SEND /app/ack} 上报的应用层送达确认。
 */
public class AckCommand
{
    /** 已收到的消息ID */
    private Long messageId;

    public Long getMessageId()
    {
        return messageId;
    }

    public void setMessageId(Long messageId)
    {
        this.messageId = messageId;
    }
}
