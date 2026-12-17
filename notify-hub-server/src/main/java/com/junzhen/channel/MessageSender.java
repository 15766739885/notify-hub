package com.junzhen.channel;

import com.junzhen.entity.NotifyMessage;
import com.junzhen.enums.ChannelType;

/**
 * 消息投递接口
 */
public interface MessageSender {

    /**
     * 获取当前渠道类型
     */
    ChannelType type();

    /**
     * 执行消息发送
     */
    void send(NotifyMessage message);
}
