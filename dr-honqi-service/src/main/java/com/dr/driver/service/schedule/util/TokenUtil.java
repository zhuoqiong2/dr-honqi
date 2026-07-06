package com.dr.driver.service.schedule.util;

import com.dr.driver.common.clients.iots.model.request.IoTSTokenRequest;
import com.dr.driver.common.clients.iots.model.response.IoTSTokenResponse;
import com.dr.driver.common.clients.iots.strategy.IoTSTokenStrategy;
import com.dr.driver.common.clients.CommonResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Token工具类，封装获取token的逻辑
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TokenUtil {
    private final IoTSTokenStrategy ioTSTokenStrategy;

    /**
     * 获取IoTS平台的访问token
     * @return token字符串，如果获取失败返回null
     */
    public String getBjbToken() {
        try {
            IoTSTokenRequest tokenRequest = new IoTSTokenRequest();
            tokenRequest.setTokenParam("HKSD");

            CommonResponse<IoTSTokenResponse> tokenResponse = ioTSTokenStrategy.invoke(tokenRequest);

            if (tokenResponse.getData() == null || !tokenResponse.getData().getSuccess() || tokenResponse.getData().getAccessToken() == null) {
                log.error("获取IoTS token失败，响应: {}", tokenResponse);
                return null;
            }

            return tokenResponse.getData().getAccessToken();
        } catch (Exception e) {
            log.error("获取IoTS token异常: {}", e.getMessage(), e);
            return null;
        }
    }
}
