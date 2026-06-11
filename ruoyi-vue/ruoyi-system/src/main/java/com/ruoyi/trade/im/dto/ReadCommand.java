package com.ruoyi.trade.im.dto;

/**
 * 客户端经 STOMP {@code SEND /app/read} 上报的会话已读事件。
 */
public class ReadCommand
{
    /** 对方学生用户ID */
    private Long peerId;

    /** 关联商品ID */
    private Long goodsId;

    public Long getPeerId()
    {
        return peerId;
    }

    public void setPeerId(Long peerId)
    {
        this.peerId = peerId;
    }

    public Long getGoodsId()
    {
        return goodsId;
    }

    public void setGoodsId(Long goodsId)
    {
        this.goodsId = goodsId;
    }
}
