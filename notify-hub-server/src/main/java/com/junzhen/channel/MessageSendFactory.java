package com.junzhen.channel;

import com.junzhen.common.exception.BusinessException;
import com.junzhen.common.result.ResultCode;
import com.junzhen.enums.ChannelType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class MessageSendFactory {

    private final Map<ChannelType, MessageSender> senderMap =
            new EnumMap<>(ChannelType.class);

    public MessageSendFactory(List<MessageSender> senders) {
        for (MessageSender sender : senders) {
            if (senderMap.putIfAbsent(sender.type(), sender) != null) {
                throw new IllegalStateException("投递渠道重复注册：" + sender.type());
            }
        }
    }

    public MessageSender getSender(ChannelType type) {
        MessageSender sender = senderMap.get(type);

        if (sender == null) {
            throw new BusinessException(ResultCode.CHANNEL_NOT_SUPPORTED);
        }

        return sender;
    }
}
