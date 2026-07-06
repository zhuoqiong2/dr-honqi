package com.dr.driver.common.clients.dragonrisehk.strategy;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.dr.driver.common.common.enums.RequestMethodEnum;
import com.dr.driver.common.clients.dragonrisehk.constant.AppApiConstant;
import com.dr.driver.common.clients.dragonrisehk.model.request.AppNtcVidRequest;
import com.dr.driver.common.clients.dragonrisehk.model.response.AppNtcVidResponse;
import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.common.common.util.HttpUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * App服务-NFC VID查询
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AppNtcVidStrategy implements AppApiStrategy<AppNtcVidRequest, AppNtcVidResponse> {

    private final HttpUtil httpUtil;

    @Override
    public CommonResponse<AppNtcVidResponse> invoke(AppNtcVidRequest request) {
        Map<String, String> paramMap = new HashMap<>();
        paramMap.put("nfc_no", request.getNfcNo());

        String url = AppApiConstant.BASE_URL + AppApiConstant.ENDPOINT_NTC_VID;
        log.info("调用App/NtcVid接口，URL: {}, paramMap: {}", url, paramMap);
        String result = httpUtil.requestWithDrLogToken(url, RequestMethodEnum.GET, paramMap);
        log.info("调用App/NtcVid接口，返回: {}", result);

        // 解析JSON对象
        JSONObject jsonObject = JSON.parseObject(result);
        JSONObject data = jsonObject.getJSONObject("data");
        if (data == null) {
            return CommonResponse.fail("无返回数据");
        }

        // 情况1: 直接返回单个对象（旧版接口）
        if (data.containsKey("vid") && !data.containsKey("items")) {
            AppNtcVidResponse response = data.toJavaObject(AppNtcVidResponse.class);
            return CommonResponse.success(response);
        }

        // 情况2: 返回items数组（新版分页接口）
        JSONArray items = data.getJSONArray("items");
        if (items == null || items.isEmpty()) {
            return CommonResponse.fail("VID不存在");
        }

        // 获取第一个匹配的item（新版接口直接返回nfc_no匹配的记录）
        String requestNfcNo = request.getNfcNo();
        JSONObject matchedItem = null;

        // 优先根据nfc_no匹配
        for (int i = 0; i < items.size(); i++) {
            JSONObject item = items.getJSONObject(i);
            if (requestNfcNo != null && requestNfcNo.equals(item.getString("nfc_no"))) {
                matchedItem = item;
                break;
            }
        }

        // 如果没有nfc_no匹配，则取第一个
        if (matchedItem == null && items.size() > 0) {
            matchedItem = items.getJSONObject(0);
        }

        if (matchedItem == null) {
            return CommonResponse.fail("VID不存在");
        }

        AppNtcVidResponse response = matchedItem.toJavaObject(AppNtcVidResponse.class);

        return CommonResponse.success(response);
    }
}