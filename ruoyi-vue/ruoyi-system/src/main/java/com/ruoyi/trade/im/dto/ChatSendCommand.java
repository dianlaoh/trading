package com.ruoyi.trade.im.dto;

/**
 * 客户端经 STOMP {@code SEND /app/chat} 发来的消息体。
 *
 * <p>{@code senderId} 不在此结构中：由 CONNECT 帧绑定的身份推导，禁止客户端注入。</p>
 */
public class ChatSendCommand
{
    /** 客户端消息幂等键（UUID），用于乐观上屏回填与去重 */
    private String clientMsgId;

    /** 接收人学生用户ID */
    private Long receiverId;

    /** 关联商品ID（管理员会话为 0） */
    private Long goodsId;

    /** 关联订单ID（可选） */
    private Long orderId;

    /** 消息内容 */
    private String content;

    public String getClientMsgId()
    {
        return clientMsgId;
    }

    public void setClientMsgId(String clientMsgId)
    {
        this.clientMsgId = clientMsgId;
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
