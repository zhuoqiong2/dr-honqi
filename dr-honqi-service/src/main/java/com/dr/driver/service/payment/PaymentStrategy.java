package com.dr.driver.service.payment;

import com.dr.driver.service.dto.PaymentRequestDTO;
import com.dr.driver.service.dto.PaymentResponseDTO;

/**
 * 支付策略接口
 */
public interface PaymentStrategy {

    /**
     * 发起充值
     * @param requestDTO 充值请求参数
     * @return 充值响应
     */
    PaymentResponseDTO recharge(PaymentRequestDTO requestDTO);

    /**
     * 发起提现
     * @param requestDTO 提现请求参数
     * @return 提现响应
     */
    PaymentResponseDTO withdraw(PaymentRequestDTO requestDTO);

    /**
     * 查询支付状态
     * @param orderNo 订单号
     * @return 支付状态
     */
    String queryPayStatus(String orderNo);

    /**
     * 关闭支付
     * @param orderNo 订单号
     * @return 是否关闭成功
     */
    boolean closePay(String orderNo);

    /**
     * 退款
     * @param requestDTO 退款请求参数
     * @return 退款响应
     */
    PaymentResponseDTO refund(PaymentRequestDTO requestDTO);

}
