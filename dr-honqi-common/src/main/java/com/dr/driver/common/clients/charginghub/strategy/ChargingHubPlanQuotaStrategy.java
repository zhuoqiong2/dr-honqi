package com.dr.driver.common.clients.charginghub.strategy;

import com.dr.driver.common.clients.charginghub.constant.ChargingHubConstant;
import com.dr.driver.common.clients.charginghub.model.request.ChargingHubPlanQuotaRequest;
import com.dr.driver.common.clients.charginghub.model.response.ChargingHubApiResponse;
import com.dr.driver.common.clients.charginghub.model.response.ChargingHubPlanQuotaResponse;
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
import java.util.TreeMap;

/**
 * 查询配额策略
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChargingHubPlanQuotaStrategy implements ChargingHubStrategy<ChargingHubPlanQuotaRequest, ChargingHubPlanQuotaResponse> {

    private final ChargingHubHttpUtil httpUtil;

    @Value("${charging-hub.base-url:https://api-dev.charginghub.app/dev/partner/api}")
    private String baseUrl;

    @Value("${charging-hub.client-key:}")
    private String clientKey;

    @Value("${charging-hub.client-id:}")
    private String clientId;

    @Override
    public CommonResponse<ChargingHubPlanQuotaResponse> invoke(ChargingHubPlanQuotaRequest request) {
        try {
            // 1. 构建请求Map
            Map<String, Object> payload = new TreeMap<>();
            payload.put("clientId", request.getClientId());
            payload.put("unit", request.getUnit());
            payload.put("value", request.getValue());

            // 2. 生成校验和时间戳
            long timestamp = ChargingHubApiUtil.getCurrentTimestamp();
            String checksum = ChargingHubApiUtil.generateChecksum(payload, clientKey, timestamp);

            log.error("=== ChargingHubPlanQuota DEBUG === clientKey={}, timestamp={}, payload={}, checksum={}", clientKey, timestamp, payload, checksum);

            // 3. 构建请求头
            Map<String, String> headers = new HashMap<>();
            headers.put(ChargingHubConstant.HEADER_CHECKSUM, checksum);
            headers.put(ChargingHubConstant.HEADER_TIMESTAMP, String.valueOf(timestamp));

            // 4. 发送请求
            String responseBody = httpUtil.post(baseUrl, ChargingHubConstant.ENDPOINT_PLAN_QUOTA, payload, headers);

            log.info("ChargingHub配额查询返回: {}", responseBody);

            // 5. 解析响应
            ChargingHubApiResponse<ChargingHubPlanQuotaResponse> response =
                    httpUtil.parseResponse(responseBody, ChargingHubPlanQuotaResponse.class);

            if (response.isSuccess()) {
                log.info("查询配额成功: unit={}, value={}, total={}, remaining={}",
                        response.getData().getUnit(), response.getData().getValue(),
                        response.getData().getTotal(), response.getData().getRemaining());
                return CommonResponse.success(response.getData());
            } else {
                return CommonResponse.fail(Integer.parseInt(response.getErrorCode()), response.getErrorMsg());
            }
        } catch (ThirdPartyException e) {
            throw e;
        } catch (Exception e) {
            log.error("查询配额失败: {}", request, e);
            throw new ThirdPartyException("查询配额失败: " + e.getMessage(), e);
        }
    }
}
