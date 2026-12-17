package com.junzhen.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.junzhen.dto.MessageSendDTO;
import com.junzhen.entity.NotifyMessage;
import com.junzhen.enums.ChannelType;
import com.junzhen.enums.MessageStatus;
import com.junzhen.mapper.NotifyMessageMapper;
import com.junzhen.vo.MessageSendVO;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MessageService {
    private final NotifyMessageMapper messageMapper;
    private final MessageDeliveryService messageDeliveryService;

    public MessageSendVO sendMessage(MessageSendDTO dto) {
        NotifyMessage message = toNotifyMessage(dto);

        try {
            // 防止网络卡顿同一条消息被投递多次,表有联合索引,重投会报错
            messageMapper.insert(message);
        } catch (DuplicateKeyException e) {
            // 查询重复的消息
            NotifyMessage existing = messageMapper.selectOne(
                    Wrappers.lambdaQuery(NotifyMessage.class)
                            .eq(NotifyMessage::getBizSystem, message.getBizSystem())
                            .eq(NotifyMessage::getMessageId, message.getMessageId())
            );

            if (existing == null) {
                throw e;
            }


            return toMessageSendVO(existing);
        }

        // 保存后进行投递
        messageDeliveryService.deliver(message);

        // 投递之后返回最新查询数据(投递后状态,错误信息等可能被修改)
        NotifyMessage newMessage = messageMapper.selectById(message.getId());
        return toMessageSendVO(newMessage);
    }

    private MessageSendVO toMessageSendVO(NotifyMessage notifyMessage) {
        MessageSendVO vo = new MessageSendVO();
        vo.setMessageId(notifyMessage.getMessageId());
        vo.setStatus(notifyMessage.getStatus());
        return vo;
    }

    private NotifyMessage toNotifyMessage(MessageSendDTO dto) {
        NotifyMessage entity = new NotifyMessage();
        entity.setBizSystem(dto.getBizSystem());
        entity.setBizType(dto.getBizType());
        entity.setMessageId(dto.getMessageId());
        entity.setChannel(
                ChannelType.fromCode(dto.getChannel()).getCode()
        );
        entity.setRetryCount(0);
        entity.setMaxRetry(3);
        entity.setReceiver(dto.getReceiver());
        entity.setTitle(dto.getTitle());
        entity.setContent(dto.getContent());
        entity.setStatus(MessageStatus.PENDING.getCode());

        return entity;
    }
}
