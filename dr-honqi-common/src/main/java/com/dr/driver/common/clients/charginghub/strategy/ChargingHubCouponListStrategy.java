package com.dr.driver.common.clients.charginghub.strategy;

import com.dr.driver.common.clients.charginghub.constant.ChargingHubConstant;
import com.dr.driver.common.clients.charginghub.model.request.ChargingHubCouponListRequest;
import com.dr.driver.common.clients.charginghub.model.response.ChargingHubApiResponse;
import com.dr.driver.common.clients.charginghub.model.response.ChargingHubCouponListResponse;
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
 * 获取优惠券列表策略
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChargingHubCouponListStrategy implements ChargingHubStrategy<ChargingHubCouponListRequest, ChargingHubCouponListResponse> {

    private final ChargingHubHttpUtil httpUtil;

    @Value("${charging-hub.base-url:https://api-dev.charginghub.app/dev/partner/api}")
    private String baseUrl;

    @Value("${charging-hub.client-key:}")
    private String clientKey;

    @Override
    public CommonResponse<ChargingHubCouponListResponse> invoke(ChargingHubCouponListRequest request) {
        try {
            // 1. 构建请求Map
            Map<String, Object> payload = new HashMap<>();
            payload.put("clientId", request.getClientId());
            if (request.getCreateFrom() != null) {
                payload.put("createFrom", request.getCreateFrom());
            }
            if (request.getCreateTo() != null) {
                payload.put("createTo", request.getCreateTo());
            }
            if (request.getModifyFrom() != null) {
                payload.put("modifyFrom", request.getModifyFrom());
            }
            if (request.getModifyTo() != null) {
                payload.put("modifyTo", request.getModifyTo());
            }
            if (request.getPhone() != null) {
                payload.put("phone", request.getPhone());
            }
            if (request.getCountryCode() != null) {
                payload.put("countryCode", request.getCountryCode());
            }
            if (request.getPage() != null) {
                payload.put("page", request.getPage());
            }
            if (request.getLimit() != null) {
                payload.put("limit", request.getLimit());
            }

            // 2. 生成校验和时间戳
            long timestamp = ChargingHubApiUtil.getCurrentTimestamp();
            String checksum = ChargingHubApiUtil.generateChecksum(payload, clientKey, timestamp);

            // 3. 构建请求头
            Map<String, String> headers = new HashMap<>();
            headers.put(ChargingHubConstant.HEADER_CHECKSUM, checksum);
            headers.put(ChargingHubConstant.HEADER_TIMESTAMP, String.valueOf(timestamp));

            // 4. 发送请求
            String responseBody = httpUtil.post(baseUrl, ChargingHubConstant.ENDPOINT_COUPON_LIST, payload, headers);

            // 5. 解析响应
            ChargingHubApiResponse<ChargingHubCouponListResponse> response =
                    httpUtil.parseResponse(responseBody, ChargingHubCouponListResponse.class);

            if (response.isSuccess()) {
                return CommonResponse.success(response.getData());
            } else {
                return CommonResponse.fail(Integer.parseInt(response.getErrorCode()), response.getErrorMsg());
            }
        } catch (ThirdPartyException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取优惠券列表失败: {}", request, e);
            throw new ThirdPartyException("获取优惠券列表失败: " + e.getMessage(), e);
        }
    }
}
