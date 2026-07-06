package com.dr.driver.common.clients.dragonrisehk.strategy;

import com.alibaba.fastjson.JSON;
import com.dr.driver.common.common.enums.RequestMethodEnum;
import com.dr.driver.common.clients.dragonrisehk.constant.AppApiConstant;
import com.dr.driver.common.clients.dragonrisehk.model.request.AppHistoricalDataRequest;
import com.dr.driver.common.clients.dragonrisehk.model.response.AppHistoricalDataResponse;
import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.common.common.util.HttpUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * App服务-历史轨迹数据查询
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AppHistoricalDataStrategy implements AppApiStrategy<AppHistoricalDataRequest, AppHistoricalDataResponse> {

    private final HttpUtil httpUtil;

    @Override
    public CommonResponse<AppHistoricalDataResponse> invoke(AppHistoricalDataRequest request) {
        Map<String, String> paramMap = new HashMap<>();
        paramMap.put("vid", request.getPlate());
        // 使用下划线格式的参数名，API要求start_time和end_time
        if (request.getStartTime() != null) {
            paramMap.put("st_t", request.getStartTime());
        }
        if (request.getEndTime() != null) {
            paramMap.put("end_t", request.getEndTime());
        }
        log.info("his_data/historical_data请求参数，车牌号: {}, 开始时间:{},结束时间: {}", request.getPlate(), request.getStartTime(),request.getEndTime());
        String url = AppApiConstant.BASE_URL + AppApiConstant.ENDPOINT_HISTORICAL_DATA;
        String result = httpUtil.requestWithDrLogToken(url, RequestMethodEnum.POST_JSON, paramMap);


        AppHistoricalDataResponse response = JSON.parseObject(result, AppHistoricalDataResponse.class);

        // 打印每条行程的d_km
        if (response != null && response.getResultMessage() != null && response.getResultMessage().getData() != null) {
            for (AppHistoricalDataResponse.TripData tripData : response.getResultMessage().getData()) {
                if (tripData.getD_km() != null && !tripData.getD_km().isEmpty()) {
                    log.info("行程数据 d_km: {}，响应结果：{}",  tripData.getD_km(), response.getSuccess());
                }
            }
        }

        return CommonResponse.success(response);
    }
}
