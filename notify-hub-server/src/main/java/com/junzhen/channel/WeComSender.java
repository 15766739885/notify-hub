package com.junzhen.channel;

import com.junzhen.entity.NotifyMessage;
import com.junzhen.enums.ChannelType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class WeComSender implements MessageSender{
    @Override
    public ChannelType type() {
        return ChannelType.WECOM;
    }

    @Override
    public void send(NotifyMessage message) {
        log.info("模拟企业微信发送成功, 消息ID: {}, 消信标题: {}, 消息正文: {}",
                message.getMessageId(),
                message.getTitle(),
                message.getContent());
    }
}
