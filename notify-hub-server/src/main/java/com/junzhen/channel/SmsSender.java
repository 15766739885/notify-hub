package com.junzhen.channel;

import com.junzhen.entity.NotifyMessage;
import com.junzhen.enums.ChannelType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class SmsSender implements MessageSender{
    @Override
    public ChannelType type() {
        return ChannelType.SMS;
    }

    @Override
    public void send(NotifyMessage message) {
        log.info("模拟短信发送成功, 短息ID: {}, 短信标题: {}, 短息正文: {}",
                message.getMessageId(),
                message.getTitle(),
                message.getContent());
    }
}
