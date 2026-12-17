package com.junzhen.channel;

import com.junzhen.entity.NotifyInbox;
import com.junzhen.entity.NotifyMessage;
import com.junzhen.enums.ChannelType;
import com.junzhen.mapper.NotifyInboxMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class InAppSender implements MessageSender{

    private final NotifyInboxMapper notifyInboxMapper;

    @Override
    public ChannelType type() {
        return ChannelType.IN_APP;
    }

    @Override
    public void send(NotifyMessage message) {
        NotifyInbox notifyInbox = toNNotifyInbox(message);

        notifyInboxMapper.insert(notifyInbox);
    }

    private NotifyInbox toNNotifyInbox(NotifyMessage message){
        NotifyInbox inbox = new NotifyInbox();

        inbox.setMessagePk(message.getId());
        inbox.setBizSystem(message.getBizSystem());
        inbox.setReceiver(message.getReceiver());
        inbox.setTitle(message.getTitle());
        inbox.setContent(message.getContent());
        inbox.setIsRead(0);

        return inbox;
    }
}
