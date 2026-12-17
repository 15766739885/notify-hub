package com.junzhen.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 消息主表
 * @TableName notify_message
 */
@TableName(value ="notify_message")
@Data
public class NotifyMessage {
    /**
     * 消息内部主键，用于详情查询和重放
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 业务消息标识，同一来源系统内唯一
     */
    private String messageId;

    /**
     * 鉴权确定的来源系统
     */
    private String bizSystem;

    /**
     * 业务类型
     */
    private String bizType;

    /**
     * 渠道：EMAIL、IN_APP、SMS、WECOM
     */
    private String channel;

    /**
     * 接收人邮箱、用户标识或手机号
     */
    private String receiver;

    /**
     * 消息标题
     */
    private String title;

    /**
     * 消息正文
     */
    private String content;

    /**
     * 0 待发送，1 发送中，2 成功，3 失败待重试，4 死信
     */
    private Integer status;

    /**
     * 已重试次数，不含首次发送
     */
    private Integer retryCount;

    /**
     * 最大重试次数
     */
    private Integer maxRetry;

    /**
     * 最近一次失败原因
     */
    private String lastError;

    /**
     * 消息创建时间
     */
    private LocalDateTime createTime;

    /**
     * 最近更新时间，用于超时恢复
     */
    private LocalDateTime updateTime;
}