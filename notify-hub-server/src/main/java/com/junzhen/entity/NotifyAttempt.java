package com.junzhen.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 投递尝试记录
 * @TableName notify_attempt
 */
@TableName(value ="notify_attempt")
@Data
public class NotifyAttempt {
    /**
     * 投递记录主键
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 关联 notify_message.id
     */
    private Long messagePk;

    /**
     * 投递序号，从 1 开始
     */
    private Integer attemptNo;

    /**
     * 本次投递渠道
     */
    private String channel;

    /**
     * 0 失败，1 成功
     */
    private Integer success;

    /**
     * 本次投递失败原因
     */
    private String errorMsg;

    /**
     * 渠道投递耗时，单位毫秒
     */
    private Integer costMs;

    /**
     * 投递记录创建时间
     */
    private LocalDateTime createTime;
}