package com.dr.driver.service.payment.impl;

import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.request.AlipayTradePagePayRequest;
import com.alipay.api.response.AlipayTradePagePayResponse;
import com.alipay.api.domain.AlipayTradePagePayModel;
import com.dr.driver.service.config.AliPayConfig;
import com.dr.driver.service.dto.PaymentRequestDTO;
import com.dr.driver.service.dto.PaymentResponseDTO;
import com.dr.driver.service.payment.PaymentStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

/**
 * 支付宝支付策略实现
 */
@Slf4j
@Component("ALI_PAY")
@RequiredArgsConstructor
public class AliPayStrategy implements PaymentStrategy {

    private final AliPayConfig aliPayConfig;

    @Override
    public PaymentResponseDTO recharge(PaymentRequestDTO requestDTO) {
        log.info("支付宝支付 - 发起充值: {}", requestDTO);
        log.info("支付宝支付配置: appId={}, gatewayUrl={}, useCertMode={}", 
                aliPayConfig.getAppId(), 
                aliPayConfig.getGatewayUrl(),
                aliPayConfig.isUseCertMode());
        
        try {
            // 1. 构建支付宝客户端
            AlipayClient alipayClient;
            log.info("使用支付宝普通公钥模式");
            alipayClient = new DefaultAlipayClient(
                    aliPayConfig.getGatewayUrl(),
                    aliPayConfig.getAppId(),
                    aliPayConfig.getAppPrivateKey(),
                    "JSON",
                    aliPayConfig.getCharset(),
                    aliPayConfig.getAlipayPublicKey(),
                    aliPayConfig.getSignType()
            );

            // 3. 创建充值请求 - 使用电脑网站支付
            AlipayTradePagePayRequest alipayRequest = new AlipayTradePagePayRequest();
            alipayRequest.setNotifyUrl(aliPayConfig.getNotifyUrl());
            alipayRequest.setReturnUrl(aliPayConfig.getReturnUrl());

            AlipayTradePagePayModel model = new AlipayTradePagePayModel();
            model.setOutTradeNo(requestDTO.getOrderNo());
            model.setTotalAmount(requestDTO.getAmount().toString());
            model.setSubject(requestDTO.getDescription());
            model.setTimeoutExpress("90m"); // 90分钟超时
            model.setProductCode("FAST_INSTANT_TRADE_PAY"); // 快速即时到账
            alipayRequest.setBizModel(model);

            // 4. 调用支付宝SDK发起充值 - 获取浏览器支付链接
            AlipayTradePagePayResponse alipayResponse = alipayClient.pageExecute(alipayRequest, "GET");
            String payUrl = alipayResponse.getBody();
            
            // 5. 处理支付宝响应
            PaymentResponseDTO responseDTO = new PaymentResponseDTO();
            responseDTO.setSuccess(true);
            responseDTO.setCode("200");
            responseDTO.setMessage("充值请求成功");
            // 只返回支付链接，其他字段设为null
            responseDTO.setOrderNo(null);
            responseDTO.setThirdTradeNo(null);
            responseDTO.setPayStatus(null);
            responseDTO.setPayUrl(payUrl);
            // 不返回extra信息
            responseDTO.setExtra(null);
            
            log.info("支付宝返回的支付链接: {}", payUrl);
            
            return responseDTO;
        } catch (Exception e) {
            log.error("支付宝充值失败: {}", e.getMessage(), e);
            throw new RuntimeException("支付宝充值失败: " + e.getMessage(), e);
        }
    }

    @Override
    public PaymentResponseDTO withdraw(PaymentRequestDTO requestDTO) {
        log.info("支付宝支付 - 发起提现: {}", requestDTO);
        log.info("支付宝支付配置: appId={}, gatewayUrl={}", 
                aliPayConfig.getAppId(), 
                aliPayConfig.getGatewayUrl());
        
        // 模拟支付宝提现调用
        PaymentResponseDTO responseDTO = new PaymentResponseDTO();
        responseDTO.setSuccess(true);
        responseDTO.setCode("200");
        responseDTO.setMessage("提现成功");
        responseDTO.setOrderNo(requestDTO.getOrderNo());
        responseDTO.setThirdTradeNo("ALI_WITHDRAW" + System.currentTimeMillis());
        responseDTO.setPayStatus("SUCCESS");
        
        return responseDTO;
    }

    @Override
    public String queryPayStatus(String orderNo) {
        log.info("支付宝支付 - 查询支付状态: {}", orderNo);
        // 模拟查询支付状态
        return "TRADE_SUCCESS";
    }

    @Override
    public boolean closePay(String orderNo) {
        log.info("支付宝支付 - 关闭支付: {}", orderNo);
        // 模拟关闭支付
        return true;
    }

    @Override
    public PaymentResponseDTO refund(PaymentRequestDTO requestDTO) {
        log.info("支付宝支付 - 退款: {}", requestDTO);
        
        // 模拟支付宝退款调用
        PaymentResponseDTO responseDTO = new PaymentResponseDTO();
        responseDTO.setSuccess(true);
        responseDTO.setCode("200");
        responseDTO.setMessage("退款成功");
        responseDTO.setOrderNo(requestDTO.getOrderNo());
        responseDTO.setThirdTradeNo("ALI_REFUND" + System.currentTimeMillis());
        
        return responseDTO;
    }

}
