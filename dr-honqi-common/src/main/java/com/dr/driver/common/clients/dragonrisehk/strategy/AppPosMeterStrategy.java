package com.dr.driver.common.clients.dragonrisehk.strategy;

import com.alibaba.fastjson.JSON;
import com.dr.driver.common.common.enums.RequestMethodEnum;
import com.dr.driver.common.clients.dragonrisehk.constant.AppApiConstant;
import com.dr.driver.common.clients.dragonrisehk.model.request.AppPosMeterRequest;
import com.dr.driver.common.clients.dragonrisehk.model.response.AppPosMeterResponse;
import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.common.common.util.HttpUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * App服务-车载计价器数据查询
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AppPosMeterStrategy implements AppApiStrategy<AppPosMeterRequest, AppPosMeterResponse> {

    private final HttpUtil httpUtil;

    @Override
    public CommonResponse<AppPosMeterResponse> invoke(AppPosMeterRequest request) {
        Map<String, String> paramMap = new HashMap<>();
        paramMap.put("vid", request.getVid());
        if (request.getSt_t() != null) {
            paramMap.put("st_t", request.getSt_t());
        }
        if (request.getEnd_t() != null) {
            paramMap.put("end_t", request.getEnd_t());
        }

        String url = AppApiConstant.BASE_URL + AppApiConstant.ENDPOINT_POS_METER;
        String result = httpUtil.requestWithDrLogToken(url, RequestMethodEnum.GET, paramMap);
        log.info("调用App/PosMeter接口，返回: {}", result);

        AppPosMeterResponse response = JSON.parseObject(result, AppPosMeterResponse.class);

        return CommonResponse.success(response);
    }
}