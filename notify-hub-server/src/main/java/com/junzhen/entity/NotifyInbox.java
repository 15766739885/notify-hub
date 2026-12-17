package com.junzhen.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 站内信
 * @TableName notify_inbox
 */
@TableName(value ="notify_inbox")
@Data
public class NotifyInbox {
    /**
     * 站内信主键
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 关联 notify_message.id，同一消息只入箱一次
     */
    private Long messagePk;

    /**
     * 来源系统，用于隔离不同系统的用户
     */
    private String bizSystem;

    /**
     * 接收用户标识
     */
    private String receiver;

    /**
     * 站内信标题
     */
    private String title;

    /**
     * 站内信正文
     */
    private String content;

    /**
     * 0 未读，1 已读
     */
    private Integer isRead;

    /**
     * 阅读时间
     */
    private LocalDateTime readTime;

    /**
     * 入箱时间
     */
    private LocalDateTime createTime;
}