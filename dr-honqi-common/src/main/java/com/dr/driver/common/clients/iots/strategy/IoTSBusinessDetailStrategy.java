package com.dr.driver.common.clients.iots.strategy;

import com.alibaba.fastjson.JSON;
import com.dr.driver.common.common.enums.RequestMethodEnum;
import com.dr.driver.common.clients.iots.constant.IoTSConstant;
import com.dr.driver.common.clients.iots.model.request.IoTSBusinessDetailRequest;
import com.dr.driver.common.clients.iots.model.response.IoTSBusinessDetailResponse;
import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.common.clients.iots.util.CacheUtil;
import com.dr.driver.common.common.util.HttpUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * IoT设备服务-营运明细查询
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IoTSBusinessDetailStrategy implements IoTSStrategy<IoTSBusinessDetailRequest, IoTSBusinessDetailResponse> {

    private final HttpUtil httpUtil;
    private final CacheUtil cacheUtil;

    @Override
    public CommonResponse<IoTSBusinessDetailResponse> invoke(IoTSBusinessDetailRequest request) {
        // 构建参数
        Map<String, String> paramMap = new HashMap<>();
        paramMap.put("AccessToken", request.getAccessToken());
        paramMap.put("VehPlate", request.getVehPlate());
        paramMap.put("BeginTime", request.getBeginTime());
        paramMap.put("EndTime", request.getEndTime());

        // 调用第三方接口（GET方式）
        String url = IoTSConstant.BASE_URL + IoTSConstant.ENDPOINT_BUSINESS_DETAIL;
        String result = httpUtil.request(url, RequestMethodEnum.GET, paramMap);
        log.info("调用IoTS/ReadDetailRecords接口，返回: {}", result);

        IoTSBusinessDetailResponse response = JSON.parseObject(result, IoTSBusinessDetailResponse.class);

        return CommonResponse.success(response);
    }
}
