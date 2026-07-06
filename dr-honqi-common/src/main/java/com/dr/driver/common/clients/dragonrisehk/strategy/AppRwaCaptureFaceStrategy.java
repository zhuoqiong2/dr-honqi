package com.dr.driver.common.clients.dragonrisehk.strategy;

import com.alibaba.fastjson.JSON;
import com.dr.driver.common.common.enums.RequestMethodEnum;
import com.dr.driver.common.clients.dragonrisehk.constant.AppApiConstant;
import com.dr.driver.common.clients.dragonrisehk.model.request.AppRwaCaptureFaceRequest;
import com.dr.driver.common.clients.dragonrisehk.model.response.AppRwaCaptureFaceResponse;
import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.common.common.util.HttpUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * App服务-RWA人脸抓拍
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AppRwaCaptureFaceStrategy implements AppApiStrategy<AppRwaCaptureFaceRequest, AppRwaCaptureFaceResponse> {

    private final HttpUtil httpUtil;

    @Override
    public CommonResponse<AppRwaCaptureFaceResponse> invoke(AppRwaCaptureFaceRequest request) {
        Map<String, String> paramMap = new HashMap<>();
        paramMap.put("plate", request.getPlate());
        paramMap.put("timestamp", String.valueOf(request.getTimestamp()));

        String url = AppApiConstant.BASE_URL + AppApiConstant.ENDPOINT_RWA_CAPTURE_FACE;
        String result = httpUtil.requestWithDrLogToken(url, RequestMethodEnum.POST_JSON, paramMap);
        log.info("调用App/RwaSnapshot接口，返回: {}", result);

        AppRwaCaptureFaceResponse response = JSON.parseObject(result, AppRwaCaptureFaceResponse.class);

        return CommonResponse.success(response);
    }
}
