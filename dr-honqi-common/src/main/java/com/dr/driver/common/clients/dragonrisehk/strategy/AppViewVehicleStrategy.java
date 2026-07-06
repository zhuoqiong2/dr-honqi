package com.dr.driver.common.clients.dragonrisehk.strategy;

import com.alibaba.fastjson.JSON;
import com.dr.driver.common.common.enums.RequestMethodEnum;
import com.dr.driver.common.clients.dragonrisehk.constant.AppApiConstant;
import com.dr.driver.common.clients.dragonrisehk.model.request.AppViewVehicleRequest;
import com.dr.driver.common.clients.dragonrisehk.model.response.AppViewVehicleResponse;
import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.common.common.util.HttpUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * App服务-车辆查询
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AppViewVehicleStrategy implements AppApiStrategy<AppViewVehicleRequest, AppViewVehicleResponse> {

    private final HttpUtil httpUtil;

    @Override
    public CommonResponse<AppViewVehicleResponse> invoke(AppViewVehicleRequest request) {
        Map<String, String> paramMap = new HashMap<>();
        paramMap.put("plate", request.getPlate());

        String url = AppApiConstant.BASE_URL + AppApiConstant.ENDPOINT_VIEW_VEHICLE;
        String result = httpUtil.requestWithDrLogToken(url, RequestMethodEnum.POST_JSON, paramMap);
        log.info("调用App/ViewVehicle接口，返回: {}", result);

        AppViewVehicleResponse response = JSON.parseObject(result, AppViewVehicleResponse.class);

        return CommonResponse.success(response);
    }
}
