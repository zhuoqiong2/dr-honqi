package com.dr.driver.service.payment.impl;

import com.dr.driver.service.config.WxPayConfig;
import com.dr.driver.service.dto.PaymentRequestDTO;
import com.dr.driver.service.dto.PaymentResponseDTO;
import com.dr.driver.service.payment.PaymentStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 微信支付策略实现
 */
@Slf4j
@Component("WX_PAY")
@RequiredArgsConstructor
public class WxPayStrategy implements PaymentStrategy {

    private final WxPayConfig wxPayConfig;

    @Override
    public PaymentResponseDTO recharge(PaymentRequestDTO requestDTO) {
        log.info("微信支付 - 发起充值: {}", requestDTO);
        log.info("微信支付配置: appId={}, mchId={}", 
                wxPayConfig.getAppId(), 
                wxPayConfig.getMchId());
        
        // 模拟微信充值调用
        PaymentResponseDTO responseDTO = new PaymentResponseDTO();
        responseDTO.setSuccess(true);
        responseDTO.setCode("200");
        responseDTO.setMessage("充值成功");
        responseDTO.setOrderNo(requestDTO.getOrderNo());
        responseDTO.setThirdTradeNo("WX" + System.currentTimeMillis());
        responseDTO.setPayStatus("SUCCESS");
        
        Map<String, Object> extra = new HashMap<>();
        extra.put("prepayId", "wx" + System.currentTimeMillis());
        extra.put("appId", wxPayConfig.getAppId());
        responseDTO.setExtra(extra);
        
        return responseDTO;
    }

    @Override
    public PaymentResponseDTO withdraw(PaymentRequestDTO requestDTO) {
        log.info("微信支付 - 发起提现: {}", requestDTO);
        log.info("微信支付配置: appId={}, mchId={}", 
                wxPayConfig.getAppId(), 
                wxPayConfig.getMchId());
        
        // 模拟微信提现调用
        PaymentResponseDTO responseDTO = new PaymentResponseDTO();
        responseDTO.setSuccess(true);
        responseDTO.setCode("200");
        responseDTO.setMessage("提现成功");
        responseDTO.setOrderNo(requestDTO.getOrderNo());
        responseDTO.setThirdTradeNo("WX_WITHDRAW" + System.currentTimeMillis());
        responseDTO.setPayStatus("SUCCESS");
        
        return responseDTO;
    }

    @Override
    public String queryPayStatus(String orderNo) {
        log.info("微信支付 - 查询支付状态: {}", orderNo);
        // 模拟查询支付状态
        return "SUCCESS";
    }

    @Override
    public boolean closePay(String orderNo) {
        log.info("微信支付 - 关闭支付: {}", orderNo);
        // 模拟关闭支付
        return true;
    }

    @Override
    public PaymentResponseDTO refund(PaymentRequestDTO requestDTO) {
        log.info("微信支付 - 退款: {}", requestDTO);
        
        // 模拟微信退款调用
        PaymentResponseDTO responseDTO = new PaymentResponseDTO();
        responseDTO.setSuccess(true);
        responseDTO.setCode("200");
        responseDTO.setMessage("退款成功");
        responseDTO.setOrderNo(requestDTO.getOrderNo());
        responseDTO.setThirdTradeNo("WX_REFUND" + System.currentTimeMillis());
        
        return responseDTO;
    }

}
