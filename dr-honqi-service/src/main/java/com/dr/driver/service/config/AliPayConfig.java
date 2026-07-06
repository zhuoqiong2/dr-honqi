package com.dr.driver.service.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 支付宝支付配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "payment.ali-pay")
public class AliPayConfig {
    private String appId;
    private String appPrivateKey;
    private String alipayPublicKey;
    private String notifyUrl;
    private String returnUrl;
    private String charset;
    private String signType;
    private String gatewayUrl;
    
    // 证书模式配置
    private String appCertPath;
    private String alipayCertPath;
    private String alipayRootCertPath;
    private boolean useCertMode;
}
