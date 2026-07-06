package com.dr.driver.common.clients.iots.strategy;

import com.alibaba.fastjson.JSON;
import com.dr.driver.common.common.enums.RequestMethodEnum;
import com.dr.driver.common.clients.iots.constant.IoTSConstant;
import com.dr.driver.common.clients.iots.model.request.IoTSVehicleInfoRequest;
import com.dr.driver.common.clients.iots.model.response.IoTSVehicleInfoResponse;
import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.common.clients.iots.util.CacheUtil;
import com.dr.driver.common.common.util.HttpUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * IoT设备服务-车辆信息查询
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IoTSVehicleInfoStrategy implements IoTSStrategy<IoTSVehicleInfoRequest, IoTSVehicleInfoResponse> {

    private final HttpUtil httpUtil;
    private final CacheUtil cacheUtil;

    @Override
    public CommonResponse<IoTSVehicleInfoResponse> invoke(IoTSVehicleInfoRequest request) {
        Map<String, String> paramMap = new HashMap<>();
        paramMap.put("accessToken", request.getAccessToken());
        paramMap.put("vehNum", request.getVehPlate());
        paramMap.put("tenantNo", "HKSD");

        String url = IoTSConstant.BASE_URL + IoTSConstant.ENDPOINT_VEHICLE_INFO;
        String result = httpUtil.request(url, RequestMethodEnum.GET, paramMap);
        log.info("调用IoTS/Vehicle/ReadVehicleInfo接口，返回: {}", result);

        // 解析JSON响应
        IoTSVehicleInfoResponse response = JSON.parseObject(result, IoTSVehicleInfoResponse.class);

        return CommonResponse.success(response);
    }
}
