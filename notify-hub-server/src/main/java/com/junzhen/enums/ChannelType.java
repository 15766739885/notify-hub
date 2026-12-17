package com.junzhen.enums;

import com.junzhen.common.exception.BusinessException;
import com.junzhen.common.result.ResultCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ChannelType {
    EMAIL("EMAIL", "邮件"),
    IN_APP("IN_APP", "站内信"),
    SMS("SMS", "短信"),
    WECOM("WECOM", "企业微信");

    private final String code;
    private final String description;

    public static ChannelType fromCode(String code) {
        for (ChannelType channelType : values()) {
            if (channelType.getCode().equalsIgnoreCase(code)) {
                return channelType;
            }
        }
        throw new BusinessException(ResultCode.CHANNEL_NOT_SUPPORTED);
    }
}
