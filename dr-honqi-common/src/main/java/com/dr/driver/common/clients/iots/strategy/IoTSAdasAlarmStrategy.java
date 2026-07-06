package com.dr.driver.common.clients.iots.strategy;

import com.alibaba.fastjson.JSON;
import com.dr.driver.common.common.enums.RequestMethodEnum;
import com.dr.driver.common.clients.iots.constant.IoTSConstant;
import com.dr.driver.common.clients.iots.model.request.IoTSAdasAlarmRequest;
import com.dr.driver.common.clients.iots.model.response.IoTSAdasAlarmResponse;
import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.common.clients.iots.util.CacheUtil;
import com.dr.driver.common.common.util.HttpUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * IoT设备服务-ADAS报警查询
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IoTSAdasAlarmStrategy implements IoTSStrategy<IoTSAdasAlarmRequest, IoTSAdasAlarmResponse> {

    private final HttpUtil httpUtil;
    private final CacheUtil cacheUtil;

    @Override
    public CommonResponse<IoTSAdasAlarmResponse> invoke(IoTSAdasAlarmRequest request) {
        Map<String, String> paramMap = new HashMap<>();
        paramMap.put("AccessToken", request.getAccessToken());
        paramMap.put("VehNum", request.getVehPlate());
        paramMap.put("BeginTime", request.getBeginTime());
        paramMap.put("EndTime", request.getEndTime());

        String url = IoTSConstant.BASE_URL + IoTSConstant.ENDPOINT_ADAS_ALARM;
        String result = httpUtil.request(url, RequestMethodEnum.POST_JSON, paramMap);
        log.info("调用IoTS/Alarm/ReadADASAlarmData接口，返回: {}", result);

        IoTSAdasAlarmResponse response = JSON.parseObject(result, IoTSAdasAlarmResponse.class);

        return CommonResponse.success(response);
    }
}
