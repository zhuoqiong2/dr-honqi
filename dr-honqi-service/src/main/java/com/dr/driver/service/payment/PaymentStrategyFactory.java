package com.dr.driver.service.payment;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 支付策略工厂
 */
@Component
public class PaymentStrategyFactory {

    private final Map<String, PaymentStrategy> paymentStrategyMap;

    @Autowired
    public PaymentStrategyFactory(Map<String, PaymentStrategy> paymentStrategyMap) {
        this.paymentStrategyMap = paymentStrategyMap;
    }

    /**
     * 根据支付渠道编码获取支付策略
     * @param channelCode 支付渠道编码
     * @return 支付策略实例
     */
    public PaymentStrategy getPaymentStrategy(String channelCode) {
        PaymentStrategy strategy = paymentStrategyMap.get(channelCode);
        if (strategy == null) {
            throw new IllegalArgumentException("不支持的支付渠道: " + channelCode);
        }
        return strategy;
    }

}
