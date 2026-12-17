-- NotifyHub 数据库初始化（MySQL 8.0，文件编码 UTF-8 无 BOM）
-- 重复执行仅创建缺失的库和表，已有表的结构和数据保持不变。
SET NAMES utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE DATABASE IF NOT EXISTS notify_hub
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE notify_hub;

-- 业务标识按原值精确匹配，避免大小写不同的消息被合并。
CREATE TABLE IF NOT EXISTS notify_message (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '消息内部主键，用于详情查询和重放',
    message_id  VARCHAR(64)  COLLATE utf8mb4_bin NOT NULL COMMENT '业务消息标识，同一来源系统内唯一',
    biz_system  VARCHAR(32)  COLLATE utf8mb4_bin NOT NULL COMMENT '鉴权确定的来源系统',
    biz_type    VARCHAR(32)  NOT NULL COMMENT '业务类型',
    channel     VARCHAR(16)  NOT NULL COMMENT '渠道：EMAIL、IN_APP、SMS、WECOM',
    receiver    VARCHAR(128) COLLATE utf8mb4_bin NOT NULL COMMENT '接收人邮箱、用户标识或手机号',
    title       VARCHAR(128) DEFAULT NULL COMMENT '消息标题',
    content     TEXT         NOT NULL COMMENT '消息正文',
    status      TINYINT      NOT NULL DEFAULT 0 COMMENT '0 待发送，1 发送中，2 成功，3 失败待重试，4 死信',
    retry_count INT          NOT NULL DEFAULT 0 COMMENT '已重试次数，不含首次发送',
    max_retry   INT          NOT NULL DEFAULT 3 COMMENT '最大重试次数',
    last_error  VARCHAR(512) DEFAULT NULL COMMENT '最近一次失败原因',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '消息创建时间',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最近更新时间，用于超时恢复',
    PRIMARY KEY (id),
    UNIQUE KEY uk_biz_message (biz_system, message_id),
    KEY idx_status_time (status, update_time),
    KEY idx_biz (biz_system, biz_type, create_time),
    KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='消息主表';

-- 手动重放保留历史记录，投递序号接续递增。
CREATE TABLE IF NOT EXISTS notify_attempt (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '投递记录主键',
    message_pk  BIGINT       NOT NULL COMMENT '关联 notify_message.id',
    attempt_no  INT          NOT NULL COMMENT '投递序号，从 1 开始',
    channel     VARCHAR(16)  NOT NULL COMMENT '本次投递渠道',
    success     TINYINT      NOT NULL COMMENT '0 失败，1 成功',
    error_msg   VARCHAR(512) DEFAULT NULL COMMENT '本次投递失败原因',
    cost_ms     INT          NOT NULL COMMENT '渠道投递耗时，单位毫秒',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '投递记录创建时间',
    PRIMARY KEY (id),
    KEY idx_message_pk (message_pk)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='投递尝试记录';

CREATE TABLE IF NOT EXISTS notify_inbox (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '站内信主键',
    message_pk  BIGINT       NOT NULL COMMENT '关联 notify_message.id，同一消息只入箱一次',
    biz_system  VARCHAR(32)  COLLATE utf8mb4_bin NOT NULL COMMENT '来源系统，用于隔离不同系统的用户',
    receiver    VARCHAR(128) COLLATE utf8mb4_bin NOT NULL COMMENT '接收用户标识',
    title       VARCHAR(128) DEFAULT NULL COMMENT '站内信标题',
    content     TEXT         NOT NULL COMMENT '站内信正文',
    is_read     TINYINT      NOT NULL DEFAULT 0 COMMENT '0 未读，1 已读',
    read_time   DATETIME     DEFAULT NULL COMMENT '阅读时间',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '入箱时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_message_pk (message_pk),
    KEY idx_receiver (biz_system, receiver, create_time),
    KEY idx_unread (biz_system, receiver, is_read)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='站内信';

-- 不预置默认账号或密码，管理员密码仅保存 BCrypt 哈希值。
CREATE TABLE IF NOT EXISTS sys_admin (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '管理员主键',
    username        VARCHAR(32)  NOT NULL COMMENT '登录账号',
    password        VARCHAR(128) NOT NULL COMMENT 'BCrypt 密码哈希值',
    nickname        VARCHAR(32)  DEFAULT NULL COMMENT '管理员昵称',
    status          TINYINT      NOT NULL DEFAULT 1 COMMENT '0 禁用，1 启用',
    last_login_time DATETIME     DEFAULT NULL COMMENT '最后登录时间',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='控制台管理员';
