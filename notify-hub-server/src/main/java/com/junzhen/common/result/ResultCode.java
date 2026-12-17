package com.junzhen.common.result;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ResultCode {

    // 通用状态码
    SUCCESS(200, "操作成功"),
    PARAM_ERROR(400, "请求参数错误"),
    UNAUTHORIZED(401, "未认证或认证已失效"),
    FORBIDDEN(403, "无访问权限"),
    NOT_FOUND(404, "请求资源不存在"),
    TOO_MANY_REQUESTS(429, "请求过于频繁，请稍后再试"),
    SYSTEM_ERROR(500, "系统内部异常"),

    // 用户及鉴权相关
    LOGIN_FAILED(1001, "用户名或密码错误", HttpStatus.UNAUTHORIZED),
    ACCOUNT_DISABLED(1002, "账号已被禁用", HttpStatus.FORBIDDEN),
    INVALID_TOKEN(1003, "Token无效", HttpStatus.UNAUTHORIZED),
    BIZ_SYSTEM_MISMATCH(1004, "业务系统不匹配", HttpStatus.FORBIDDEN),

    // 消息相关
    MESSAGE_NOT_FOUND(2001, "消息不存在", HttpStatus.NOT_FOUND),
    MESSAGE_STATUS_ERROR(2002, "消息状态异常", HttpStatus.CONFLICT),
    MESSAGE_RETRY_NOT_ALLOWED(2003, "当前消息状态不允许重放", HttpStatus.CONFLICT),

    // 渠道相关
    CHANNEL_NOT_SUPPORTED(3001, "不支持的消息渠道", HttpStatus.BAD_REQUEST),
    RECEIVER_INVALID(3002, "接收人格式错误", HttpStatus.BAD_REQUEST);

    private final int code;
    private final String message;
    private final HttpStatus httpStatus;

    ResultCode(int code, String message) {
        this(code, message, HttpStatus.valueOf(code));
    }

    ResultCode(int code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }
}