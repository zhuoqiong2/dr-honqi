package com.dr.driver.common.clients.charginghub.strategy;

import com.dr.driver.common.clients.charginghub.constant.ChargingHubConstant;
import com.dr.driver.common.clients.charginghub.model.request.ChargingHubCouponGenerateRequest;
import com.dr.driver.common.clients.charginghub.model.response.ChargingHubApiResponse;
import com.dr.driver.common.clients.charginghub.model.response.ChargingHubCouponDetailResponse;
import com.dr.driver.common.clients.charginghub.util.ChargingHubApiUtil;
import com.dr.driver.common.clients.charginghub.util.ChargingHubHttpUtil;
import com.dr.driver.common.common.exception.ThirdPartyException;
import com.dr.driver.common.clients.CommonResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * 生成优惠券策略
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChargingHubCouponGenerateStrategy implements ChargingHubStrategy<ChargingHubCouponGenerateRequest, ChargingHubCouponDetailResponse> {

    private final ChargingHubHttpUtil httpUtil;

    @Value("${charging-hub.base-url:https://api-dev.charginghub.app/dev/partner/api}")
    private String baseUrl;

    @Value("${charging-hub.client-key:}")
    private String clientKey;

    @Override
    public CommonResponse<ChargingHubCouponDetailResponse> invoke(ChargingHubCouponGenerateRequest request) {
        try {
            // 1. 构建请求Map
            Map<String, Object> payload = getStringObjectMap(request);

            // 2. 生成校验和时间戳
            long timestamp = ChargingHubApiUtil.getCurrentTimestamp();
            String checksum = ChargingHubApiUtil.generateChecksum(payload, clientKey, timestamp);

            log.error("=== ChargingHub DEBUG === clientKey={}, timestamp={}, payload={}, checksum={}", clientKey, timestamp, payload, checksum);
            // 3. 构建请求头
            Map<String, String> headers = new HashMap<>();
            headers.put(ChargingHubConstant.HEADER_CHECKSUM, checksum);
            headers.put(ChargingHubConstant.HEADER_TIMESTAMP, String.valueOf(timestamp));

            // 4. 发送请求
            String responseBody = httpUtil.post(baseUrl, ChargingHubConstant.ENDPOINT_COUPON_GENERATE, payload, headers);

            // 5. 解析响应
            ChargingHubApiResponse<ChargingHubCouponDetailResponse> response =
                    httpUtil.parseResponse(responseBody, ChargingHubCouponDetailResponse.class);

            log.error("=== ChargingHub RESPONSE === isSuccess={}, data={}", response.isSuccess(), response.getData());

            if (response.isSuccess()) {
                return CommonResponse.success(response.getData());
            } else {
                return CommonResponse.fail(Integer.parseInt(response.getErrorCode()), response.getErrorMsg());
            }
        } catch (ThirdPartyException e) {
            throw e;
        } catch (Exception e) {
            log.error("生成优惠券失败: {}", request, e);
            throw new ThirdPartyException("生成优惠券失败: " + e.getMessage(), e);
        }
    }

    private static Map<String, Object> getStringObjectMap(ChargingHubCouponGenerateRequest request) {
        // 使用TreeMap按字母顺序，与checksum计算保持一致
        Map<String, Object> payload = new TreeMap<>();
        payload.put("clientId", request.getClientId());
        payload.put("unit", request.getUnit());
        payload.put("value", request.getValue());
        payload.put("period", request.getPeriod());
        payload.put("periodUnit", request.getPeriodUnit());
        if (request.getEffectiveFrom() != null) {
            payload.put("effectiveFrom", request.getEffectiveFrom());
        }
        payload.put("countryCode", request.getCountryCode());
        payload.put("phone", request.getPhone());
        if (request.getReferenceId() != null) {
            payload.put("referenceId", request.getReferenceId());
        }
        return payload;
    }
}
