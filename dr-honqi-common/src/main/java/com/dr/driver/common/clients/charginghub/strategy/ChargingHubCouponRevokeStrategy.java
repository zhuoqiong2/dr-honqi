package com.dr.driver.common.clients.charginghub.strategy;

import com.dr.driver.common.clients.charginghub.constant.ChargingHubConstant;
import com.dr.driver.common.clients.charginghub.model.request.ChargingHubCouponRevokeRequest;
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
import java.util.Map;

/**
 * 撤销优惠券策略
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChargingHubCouponRevokeStrategy implements ChargingHubStrategy<ChargingHubCouponRevokeRequest, ChargingHubCouponDetailResponse> {

    private final ChargingHubHttpUtil httpUtil;

    @Value("${charging-hub.base-url:https://api-dev.charginghub.app/dev/partner/api}")
    private String baseUrl;

    @Value("${charging-hub.client-key:}")
    private String clientKey;

    @Override
    public CommonResponse<ChargingHubCouponDetailResponse> invoke(ChargingHubCouponRevokeRequest request) {
        try {
            // 1. 构建请求Map
            Map<String, Object> payload = new HashMap<>();
            payload.put("clientId", request.getClientId());
            payload.put("couponId", request.getCouponId());

            // 2. 生成校验和时间戳
            long timestamp = ChargingHubApiUtil.getCurrentTimestamp();
            String checksum = ChargingHubApiUtil.generateChecksum(payload, clientKey, timestamp);

            // 3. 构建请求头
            Map<String, String> headers = new HashMap<>();
            headers.put(ChargingHubConstant.HEADER_CHECKSUM, checksum);
            headers.put(ChargingHubConstant.HEADER_TIMESTAMP, String.valueOf(timestamp));

            // 4. 发送请求
            String responseBody = httpUtil.post(baseUrl, ChargingHubConstant.ENDPOINT_COUPON_REVOKE, payload, headers);

            // 5. 解析响应
            ChargingHubApiResponse<ChargingHubCouponDetailResponse> response =
                    httpUtil.parseResponse(responseBody, ChargingHubCouponDetailResponse.class);

            if (response.isSuccess()) {
                return CommonResponse.success(response.getData());
            } else {
                return CommonResponse.fail(Integer.parseInt(response.getErrorCode()), response.getErrorMsg());
            }
        } catch (ThirdPartyException e) {
            throw e;
        } catch (Exception e) {
            log.error("撤销优惠券失败: {}", request, e);
            throw new ThirdPartyException("撤销优惠券失败: " + e.getMessage(), e);
        }
    }
}
