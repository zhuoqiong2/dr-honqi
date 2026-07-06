package com.dr.driver.common.clients.charginghub.strategy;

import com.dr.driver.common.clients.charginghub.model.webhook.ChargingHubWebhookRequest;
import com.dr.driver.common.clients.charginghub.util.ChargingHubApiUtil;
import com.dr.driver.common.clients.CommonResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Webhook回调处理策略
 */
@Slf4j
@Component
public class ChargingHubWebhookStrategy {

    @Value("${charging-hub.client-key:}")
    private String clientKey;

    /**
     * 处理Webhook回调
     * 1. 验证时间戳
     * 2. 验证校验和
     * 3. 处理优惠券变更
     *
     * @param request Webhook请求
     * @param handler 具体业务处理器
     * @return 处理结果
     */
    public CommonResponse<Void> handleWebhook(ChargingHubWebhookRequest request, WebhookHandler handler) {
        // 1. 验证时间戳
        if (!ChargingHubApiUtil.isValidTimestamp(request.getTimestamp())) {
            log.warn("Webhook时间戳无效: timestamp={}", request.getTimestamp());
            return CommonResponse.fail(1, "Invalid timestamp");
        }

        // 2. 验证校验和
        Map<String, Object> payload = new HashMap<>();
        payload.put("couponId", request.getCouponId());
        payload.put("referenceId", request.getReferenceId());
        payload.put("usage", request.getUsage());
        payload.put("status", request.getStatus());
        payload.put("modifiedTs", request.getModifiedTs());
        payload.put("timestamp", request.getTimestamp());

        if (!ChargingHubApiUtil.verifyWebhookChecksum(payload, clientKey, request.getChecksum())) {
            log.warn("Webhook校验和验证失败: checksum={}", request.getChecksum());
            return CommonResponse.fail(1, "Invalid checksum");
        }

        // 3. 处理优惠券变更
        try {
            handler.handle(request);
            return CommonResponse.success(null);
        } catch (Exception e) {
            log.error("处理Webhook失败: {}", request, e);
            return CommonResponse.fail(1, "Handle webhook failed: " + e.getMessage());
        }
    }

    /**
     * Webhook处理器接口
     */
    public interface WebhookHandler {
        /**
         * 处理优惠券变更
         *
         * @param request Webhook请求
         */
        void handle(ChargingHubWebhookRequest request);
    }
}
