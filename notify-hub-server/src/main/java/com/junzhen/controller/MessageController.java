package com.junzhen.controller;

import com.junzhen.common.exception.BusinessException;
import com.junzhen.common.result.Result;
import com.junzhen.common.result.ResultCode;
import com.junzhen.dto.MessageSendDTO;
import com.junzhen.service.MessageService;
import com.junzhen.vo.MessageSendVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/messages")
public class MessageController {
    private final MessageService messageService;

    @PostMapping("/send")
    public Result<MessageSendVO> send(
            @RequestBody @Valid MessageSendDTO dto,
            @RequestAttribute("bizSystem") String bizSystem) {
        BusinessException.check(
                bizSystem.equals(dto.getBizSystem()),
                ResultCode.BIZ_SYSTEM_MISMATCH
        );

        return Result.success(messageService.sendMessage(dto));
    }
}
