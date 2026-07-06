package com.dr.driver.common.clients.iots.strategy;

import com.alibaba.fastjson.JSON;
import com.dr.driver.common.common.enums.RequestMethodEnum;
import com.dr.driver.common.clients.iots.constant.IoTSConstant;
import com.dr.driver.common.clients.iots.model.request.IoTSTokenRequest;
import com.dr.driver.common.clients.iots.model.response.IoTSTokenResponse;
import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.common.clients.iots.util.CacheUtil;
import com.dr.driver.common.common.util.HttpUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * IoT设备服务-获取令牌接口
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IoTSTokenStrategy implements IoTSStrategy<IoTSTokenRequest, IoTSTokenResponse> {

    private final HttpUtil httpUtil;
    private final CacheUtil cacheUtil;

    @Override
    public CommonResponse<IoTSTokenResponse> invoke(IoTSTokenRequest request) {
        // 构建完整URL
        String url = IoTSConstant.BASE_URL + IoTSConstant.ENDPOINT_TOKEN + "?" + IoTSConstant.TOKEN_PARAM;

        // 调用第三方接口
        String result = httpUtil.request(url, RequestMethodEnum.GET, null);
        IoTSTokenResponse tokenResponse = JSON.parseObject(result, IoTSTokenResponse.class);

        // 缓存令牌
        if (tokenResponse.getSuccess() && cacheUtil.isNotEmpty(tokenResponse.getAccessToken())) {
            cacheUtil.setToken(tokenResponse.getAccessToken(), result);
            log.info("IoTS令牌获取成功并缓存");
        }

        return CommonResponse.success(tokenResponse);
    }
}
