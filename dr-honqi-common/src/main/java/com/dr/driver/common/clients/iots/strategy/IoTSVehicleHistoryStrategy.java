package com.dr.driver.common.clients.iots.strategy;

import com.dr.driver.common.common.enums.RequestMethodEnum;
import com.dr.driver.common.clients.iots.constant.IoTSConstant;
import com.dr.driver.common.clients.iots.model.request.IoTSVehicleHistoryRequest;
import com.dr.driver.common.clients.iots.model.response.IoTSVehicleHistoryResponse;
import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.common.clients.iots.util.CacheUtil;
import com.dr.driver.common.common.util.HttpUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * IoT设备服务-车辆历史轨迹查询
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IoTSVehicleHistoryStrategy implements IoTSStrategy<IoTSVehicleHistoryRequest, IoTSVehicleHistoryResponse> {

    private final HttpUtil httpUtil;
    private final CacheUtil cacheUtil;

    @Override
    public CommonResponse<IoTSVehicleHistoryResponse> invoke(IoTSVehicleHistoryRequest request) {
        Map<String, String> paramMap = new HashMap<>();
        paramMap.put("AccessToken", request.getAccessToken());
        paramMap.put("BeginTime", request.getBeginTime());
        paramMap.put("EndTime", request.getEndTime());
        paramMap.put("VehNum", request.getVehNum());
        if (request.getCoordType() != null) {
            paramMap.put("Coordtype", String.valueOf(request.getCoordType()));
        }

        String url = IoTSConstant.BASE_URL + IoTSConstant.ENDPOINT_VEHICLE_HISTORY;
        String result = httpUtil.request(url, RequestMethodEnum.POST_JSON, paramMap);
        log.info("调用IoTS/DynData/ReadHistoryData接口，返回: {}", result);

        IoTSVehicleHistoryResponse response = new IoTSVehicleHistoryResponse();
        // 解析响应...

        return CommonResponse.success(response);
    }
}
