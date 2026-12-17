package com.junzhen.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 控制台管理员
 * @TableName sys_admin
 */
@TableName(value ="sys_admin")
@Data
public class SysAdmin {
    /**
     * 管理员主键
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 登录账号
     */
    private String username;

    /**
     * BCrypt 密码哈希值
     */
    private String password;

    /**
     * 管理员昵称
     */
    private String nickname;

    /**
     * 0 禁用，1 启用
     */
    private Integer status;

    /**
     * 最后登录时间
     */
    private LocalDateTime lastLoginTime;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}