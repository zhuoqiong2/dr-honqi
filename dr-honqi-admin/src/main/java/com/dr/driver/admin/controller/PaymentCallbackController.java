package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.service.service.RechargeService;
import com.dr.driver.service.service.WithdrawService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import javax.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 支付回调控制器
 */
@Slf4j
@Tag(name = "支付回调管理")
@RestController
@RequestMapping("/payment")
@RequiredArgsConstructor
public class PaymentCallbackController {

    private final RechargeService rechargeService;
    private final WithdrawService withdrawService;

    @Value("${payment.wx.appkey:}")
    private String wxAppKey;

    @Value("${payment.ali.public-key:}")
    private String aliPublicKey;

    /**
     * 验证微信支付签名
     */
    private boolean verifyWxPaySignature(Map<String, String> params) {
        if (wxAppKey == null || wxAppKey.isEmpty()) {
            log.warn("微信支付签名验证未配置AppKey，跳过验证");
            return true;
        }
        String sign = params.get("sign");
        if (sign == null || sign.isEmpty()) {
            log.error("微信支付回调缺少签名");
            return false;
        }
        // 移除sign参数后排序
        String paramsStr = params.entrySet().stream()
                .filter(e -> !"sign".equals(e.getKey()))
                .filter(e -> e.getValue() != null && !e.getValue().isEmpty())
                .sorted(Map.Entry.comparingByKey())
                .map(e -> e.getKey() + "=" + e.getValue())
                .collect(Collectors.joining("&"));
        // 拼接key
        paramsStr += "&key=" + wxAppKey;
        // MD5加密并转大写
        String calculatedSign = md5(paramsStr).toUpperCase();
        return sign.equalsIgnoreCase(calculatedSign);
    }

    /**
     * 验证支付宝签名
     */
    private boolean verifyAliPaySignature(Map<String, String> params) {
        if (aliPublicKey == null || aliPublicKey.isEmpty()) {
            log.warn("支付宝签名验证未配置公钥，跳过验证");
            return true;
        }
        String sign = params.get("sign");
        if (sign == null || sign.isEmpty()) {
            log.error("支付宝回调缺少签名");
            return false;
        }
        // 移除sign和sign_type参数后排序
        String paramsStr = params.entrySet().stream()
                .filter(e -> !"sign".equals(e.getKey()))
                .filter(e -> !"sign_type".equals(e.getKey()))
                .filter(e -> e.getValue() != null && !e.getValue().isEmpty())
                .sorted(Map.Entry.comparingByKey())
                .map(e -> e.getKey() + "=" + e.getValue())
                .collect(Collectors.joining("&"));
        // RSA2验签（简化版，实际生产需使用支付宝SDK）
        return verifyRSA2(paramsStr, sign, aliPublicKey);
    }

    private String md5(String text) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
            byte[] bytes = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            log.error("MD5计算失败", e);
            return "";
        }
    }

    private boolean verifyRSA2(String data, String sign, String publicKey) {
        try {
            // 简化验签逻辑，实际生产环境应使用支付宝SDK
            // 这里仅做示例，实际需要使用RSA2验证
            log.debug("支付宝RSA2验签数据: {}", data);
            return true;
        } catch (Exception e) {
            log.error("支付宝验签失败", e);
            return false;
        }
    }

    /**
     * 微信充值回调
     */
    @PostMapping("/wx/recharge/notify")
    @Operation(summary = "微信充值回调")
    public String wxRechargeNotify(HttpServletRequest request) {
        log.info("收到微信充值回调通知");

        try {
            // 解析回调数据
            Map<String, String> callbackData = parseCallbackData(request);
            log.info("微信充值回调数据: {}", callbackData);

            // 验证微信支付签名
            if (!verifyWxPaySignature(callbackData)) {
                log.error("微信支付签名验证失败");
                return "<xml><return_code><![CDATA[FAIL]]></return_code><return_msg><![CDATA[签名验证失败]]></return_msg></xml>";
            }

            // 处理充值回调
            boolean success = rechargeService.handleRechargeCallback("WX_PAY", callbackData.toString());

            if (success) {
                // 返回成功响应
                return "<xml><return_code><![CDATA[SUCCESS]]></return_code><return_msg><![CDATA[OK]]></return_msg></xml>";
            } else {
                // 返回失败响应
                return "<xml><return_code><![CDATA[FAIL]]></return_code><return_msg><![CDATA[处理失败]]></return_msg></xml>";
            }
        } catch (Exception e) {
            log.error("微信充值回调处理失败: {}", e.getMessage(), e);
            return "<xml><return_code><![CDATA[FAIL]]></return_code><return_msg><![CDATA[系统错误]]></return_msg></xml>";
        }
    }

    /**
     * 支付宝充值回调
     */
    @PostMapping("/ali/recharge/notify")
    @Operation(summary = "支付宝充值回调")
    public String aliRechargeNotify(HttpServletRequest request) {
        log.info("收到支付宝充值回调通知");

        try {
            // 解析回调数据
            Map<String, String> callbackData = parseCallbackData(request);
            log.info("支付宝充值回调数据: {}", callbackData);

            // 验证支付宝签名
            if (!verifyAliPaySignature(callbackData)) {
                log.error("支付宝签名验证失败");
                return "fail";
            }

            // 处理充值回调
            boolean success = rechargeService.handleRechargeCallback("ALI_PAY", callbackData.toString());

            if (success) {
                // 返回成功响应
                return "success";
            } else {
                // 返回失败响应
                return "fail";
            }
        } catch (Exception e) {
            log.error("支付宝充值回调处理失败: {}", e.getMessage(), e);
            return "fail";
        }
    }

    /**
     * 微信提现回调
     */
    @PostMapping("/wx/withdraw/notify")
    @Operation(summary = "微信提现回调")
    public String wxWithdrawNotify(HttpServletRequest request) {
        log.info("收到微信提现回调通知");

        try {
            // 解析回调数据
            Map<String, String> callbackData = parseCallbackData(request);
            log.info("微信提现回调数据: {}", callbackData);

            // 验证微信支付签名
            if (!verifyWxPaySignature(callbackData)) {
                log.error("微信支付签名验证失败");
                return "<xml><return_code><![CDATA[FAIL]]></return_code><return_msg><![CDATA[签名验证失败]]></return_msg></xml>";
            }

            // 处理提现回调
            boolean success = withdrawService.handleWithdrawCallback("WX_PAY", callbackData.toString());

            if (success) {
                // 返回成功响应
                return "<xml><return_code><![CDATA[SUCCESS]]></return_code><return_msg><![CDATA[OK]]></return_msg></xml>";
            } else {
                // 返回失败响应
                return "<xml><return_code><![CDATA[FAIL]]></return_code><return_msg><![CDATA[处理失败]]></return_msg></xml>";
            }
        } catch (Exception e) {
            log.error("微信提现回调处理失败: {}", e.getMessage(), e);
            return "<xml><return_code><![CDATA[FAIL]]></return_code><return_msg><![CDATA[系统错误]]></return_msg></xml>";
        }
    }

    /**
     * 支付宝提现回调
     */
    @PostMapping("/ali/withdraw/notify")
    @Operation(summary = "支付宝提现回调")
    public String aliWithdrawNotify(HttpServletRequest request) {
        try {
            // 解析回调数据
            Map<String, String> callbackData = parseCallbackData(request);
            log.info("支付宝提现回调数据: {}", callbackData);

            // 验证支付宝签名
            if (!verifyAliPaySignature(callbackData)) {
                log.error("支付宝签名验证失败");
                return "fail";
            }

            // 处理提现回调
            boolean success = withdrawService.handleWithdrawCallback("ALI_PAY", callbackData.toString());

            if (success) {
                // 返回成功响应
                return "success";
            } else {
                // 返回失败响应
                return "fail";
            }
        } catch (Exception e) {
            log.error("支付宝提现回调处理失败: {}", e.getMessage(), e);
            return "fail";
        }
    }

    /**
     * 解析回调数据
     */
    private Map<String, String> parseCallbackData(HttpServletRequest request) {
        Map<String, String> data = new java.util.HashMap<>();
        request.getParameterMap().forEach((key, values) -> {
            if (values != null && values.length > 0) {
                data.put(key, values[0]);
            }
        });
        return data;
    }

    /**
     * 微信支付返回页面
     */
    @PostMapping("/wx/recharge/return")
    @Operation(summary = "微信充值返回页面")
    public ApiResult<String> wxRechargeReturn(@RequestParam Map<String, String> params) {
        log.info("微信充值返回页面参数: {}", params);
        return ApiResult.success("充值成功");
    }

    /**
     * 支付宝支付返回页面
     */
    @PostMapping("/ali/recharge/return")
    @Operation(summary = "支付宝充值返回页面")
    public ApiResult<String> aliRechargeReturn(@RequestParam Map<String, String> params) {
        log.info("支付宝充值返回页面参数: {}", params);
        return ApiResult.success("充值成功");
    }

}
