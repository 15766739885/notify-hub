package com.junzhen.common.exception;

import com.junzhen.common.result.Result;
import com.junzhen.common.result.ResultCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;


@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Void>> handleBusinessException(BusinessException e) {
        log.warn("业务异常, {}", e.getMessage());
        return ResponseEntity.status(e.getResultCode().getHttpStatus())
                .body(Result.fail(e.getResultCode(), e.getMessage()));
    }

    @ExceptionHandler(BindException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleBindException(BindException e) {
        String message = e.getBindingResult()
                .getAllErrors()
                .stream()
                .findFirst()
                .map(DefaultMessageSourceResolvable::getDefaultMessage)
                .orElse(ResultCode.PARAM_ERROR.getMessage());

        log.warn("参数校验异常, {}", message);
        return Result.fail(ResultCode.PARAM_ERROR, message);
    }

    /**
     * 请求体解析异常
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleHttpMessageNotReadableException(
            HttpMessageNotReadableException e) {
        log.warn("请求体解析异常");
        return Result.fail(ResultCode.PARAM_ERROR, "请求体格式错误");
    }

    /**
     * 系统异常兜底
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> handleException(Exception e) {
        if (e instanceof ErrorResponse errorResponse) {
            int status = errorResponse.getStatusCode().value();
            return ResponseEntity.status(status)
                    .headers(errorResponse.getHeaders())
                    .body(new Result<>(status, "请求处理失败", null));
        }

        log.error("系统内部异常", e);
        return ResponseEntity.internalServerError()
                .body(Result.fail(ResultCode.SYSTEM_ERROR));
    }
}
