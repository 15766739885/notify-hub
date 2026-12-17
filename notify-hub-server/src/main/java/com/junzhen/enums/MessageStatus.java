package com.junzhen.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum MessageStatus {
    PENDING(0, "待发送"),
    SENDING(1, "发送中"),
    SUCCESS(2, "发送成功"),
    RETRYING(3, "失败待重试"),
    DEAD(4, "死信");

    private final Integer code;
    private final String description;
}
