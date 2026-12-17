package com.junzhen.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.junzhen.entity.NotifyAttempt;
import com.junzhen.entity.NotifyMessage;
import com.junzhen.enums.MessageStatus;
import com.junzhen.mapper.NotifyAttemptMapper;
import com.junzhen.mapper.NotifyMessageMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeliveryResultService {
    private final NotifyAttemptMapper attemptMapper;
    private final NotifyMessageMapper messageMapper;

    @Transactional
    public void saveAttemptMessage(NotifyMessage message, boolean success, String errorMsg, long costMs) {
        // 截取错误信息
        String errMsg = StrUtil.subByCodePoint(errorMsg, 0, 512);

        // 当前状态
        MessageStatus currentStatus;

        if (success) {
            currentStatus = MessageStatus.SUCCESS;
        } else if (message.getRetryCount() >= message.getMaxRetry()) {
            currentStatus = MessageStatus.DEAD;
        } else {
            currentStatus = MessageStatus.RETRYING;
        }

        // 修改状态
        if (!tryUpdateStatus(message, currentStatus, errMsg)) {
            log.warn("消息状态更新失败, 当前状态:: {}, 消息ID: {}",
                    currentStatus, message.getMessageId());
            return;
        }

        // 查询最大投递次数
        int maxAttemptNo = attemptMapper.selectMaxAttemptNo(message.getId());

        NotifyAttempt attempt = new NotifyAttempt();
        attempt.setMessagePk(message.getId());
        attempt.setAttemptNo(maxAttemptNo + 1);
        attempt.setChannel(message.getChannel());
        attempt.setSuccess(success ? 1 : 0);
        attempt.setErrorMsg(errMsg);
        attempt.setCostMs(Math.toIntExact(costMs));

        attemptMapper.insert(attempt);
    }


    private boolean tryUpdateStatus(NotifyMessage message,
                                    MessageStatus status,
                                    String errorMsg) {
        int count = messageMapper.update(
                Wrappers.lambdaUpdate(NotifyMessage.class)
                        .eq(NotifyMessage::getId, message.getId())
                        .eq(NotifyMessage::getStatus, MessageStatus.SENDING.getCode())
                        .eq(NotifyMessage::getRetryCount, message.getRetryCount())  // 防止网络抖动造成内存数据与数据库数据不一致,造成明明已经死信还在重新尝试
                        .set(NotifyMessage::getLastError, errorMsg)
                        .set(NotifyMessage::getStatus, status.getCode())
                        .setSql(status == MessageStatus.RETRYING,
                                "retry_count = retry_count + 1")
        );

        return count == 1;
    }
}
