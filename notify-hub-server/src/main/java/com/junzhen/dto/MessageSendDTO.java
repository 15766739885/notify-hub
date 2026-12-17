package com.junzhen.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class MessageSendDTO {

    @NotBlank(message = "业务系统不能为空")
    @Size(max = 32, message = "业务系统不能超过 32 个字符")
    private String bizSystem;

    @NotBlank(message = "业务类型不能为空")
    @Size(max = 32, message = "业务类型不能超过 32 个字符")
    private String bizType;

    @NotBlank(message = "消息ID不能为空")
    @Size(max = 64, message = "消息ID不能超过64个字符")
    private String messageId;

    @NotBlank(message = "通知渠道不能为空")
    @Size(max = 16, message = "通知渠道不能超过 16 个字符")
    private String channel;

    @NotBlank(message = "接收人不能为空")
    @Size(max = 128, message = "接收人不能超过 128 个字符")
    private String receiver;

    @Size(max = 128, message = "标题不能超过 128 个字符")
    private String title;

    @NotBlank(message = "正文不能为空")
    private String content;
}
