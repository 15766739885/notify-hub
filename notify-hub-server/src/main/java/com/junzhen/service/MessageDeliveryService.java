package com.junzhen.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.junzhen.channel.MessageSendFactory;
import com.junzhen.channel.MessageSender;
import com.junzhen.entity.NotifyMessage;
import com.junzhen.enums.ChannelType;
import com.junzhen.enums.MessageStatus;
import com.junzhen.mapper.NotifyMessageMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class MessageDeliveryService {

    private final NotifyMessageMapper messageMapper;
    private final MessageSendFactory messageSendFactory;
    private final DeliveryResultService deliveryResultService;

    public void deliver(NotifyMessage message) {
        // 先通过工厂找对应渠道进行投递
        ChannelType type = ChannelType.fromCode(message.getChannel());
        MessageSender sender = messageSendFactory.getSender(type);

        // 找到待发送的消息,尝试改为发送中,能改再进行发送
        if (!tryMarkSending(message.getId())) {
            return;
        }

        long start = System.nanoTime();
        boolean success = false;  // 是否成功
        String errorMsg = null; // 失败原因
        long costMs = 0; // 耗时
        try {
            sender.send(message);
            success = true;
        } catch (Exception e) {
            errorMsg = e.getMessage();
        } finally {
            costMs = TimeUnit.NANOSECONDS.toMillis(
                    System.nanoTime() - start
            );
        }

        // 判断是否成功从而决定是否修改状态,不管成不成都记录投递记录
        deliveryResultService.saveAttemptMessage(message, success, errorMsg, costMs);

    }

    /**
     * CAS 尝试将消息待发送中消息改为发送中
     *
     * @param id
     * @return
     */
    private boolean tryMarkSending(Long id) {
        int rows = messageMapper.update(
                null,
                Wrappers.lambdaUpdate(NotifyMessage.class)
                        .eq(NotifyMessage::getId, id)
                        .eq(NotifyMessage::getStatus, MessageStatus.PENDING.getCode())
                        .set(NotifyMessage::getStatus, MessageStatus.SENDING.getCode())
        );

        return rows == 1;
    }
}
