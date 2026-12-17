package com.junzhen.service;

import cn.hutool.core.util.StrUtil;
import com.junzhen.common.exception.BusinessException;
import com.junzhen.common.result.ResultCode;
import com.junzhen.config.NotifyProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;


@Service
@RequiredArgsConstructor
public class TokenService {
    private final NotifyProperties notifyProperties;

    /**
     * 根据 token 解析出对应的业务系统
     * @return
     */
    public String getBizSystemByToken(String token) {
        BusinessException.check(StrUtil.isNotBlank(token), ResultCode.INVALID_TOKEN);
        Map<String, String> clients = notifyProperties.getClients();

        for (Map.Entry<String, String> entry : clients.entrySet()) {
            if (token.equals(entry.getValue())) {
                return entry.getKey();
            }
        }

        throw new BusinessException(ResultCode.INVALID_TOKEN);
    }
}
