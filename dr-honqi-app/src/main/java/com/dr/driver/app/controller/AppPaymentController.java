package com.dr.driver.app.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dr.driver.common.common.context.AppUserContext;
import com.dr.driver.common.common.dto.request.app.AppResult;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.service.dto.PaymentChannelDTO;
import com.dr.driver.service.dto.RechargeRequestDTO;
import com.dr.driver.service.dto.RechargeResponseDTO;

import com.dr.driver.service.dto.WithdrawRequestDTO;
import com.dr.driver.service.dto.WithdrawResponseDTO;
import com.dr.driver.service.entity.DriverPayChannel;
import com.dr.driver.service.mapper.DriverPayChannelMapper;
import com.dr.driver.service.service.RechargeService;

import com.dr.driver.service.service.WithdrawService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 支付相关接口
 */
@Slf4j
@Tag(name = "支付管理")
@RestController
@RequestMapping("/payment")
@RequiredArgsConstructor
public class AppPaymentController {

    private final RechargeService rechargeService;
    private final WithdrawService withdrawService;

    private final DriverPayChannelMapper driverPayChannelMapper;

    /**
     * 获取支付渠道列表
     */
    @GetMapping("/channels")
    @Operation(summary = "获取支付渠道列表")
    public AppResult<List<PaymentChannelDTO>> getPaymentChannels() {
        log.info("获取支付渠道列表");

        try {
            // 查询所有启用的支付渠道
            List<DriverPayChannel> payChannels = driverPayChannelMapper.selectList(
                    new LambdaQueryWrapper<DriverPayChannel>()
                            .eq(DriverPayChannel::getStatus, 1) // 1-启用
                            .orderByAsc(DriverPayChannel::getSort)
            );

            // 转换为DTO列表
            List<PaymentChannelDTO> channels = payChannels.stream().map(channel -> {
                PaymentChannelDTO dto = new PaymentChannelDTO();
                dto.setChannelCode(channel.getChannelCode());
                dto.setChannelName(channel.getChannelName());
                dto.setStatus(channel.getStatus());
                
                // 根据渠道编码设置图标URL
                String iconUrl = "";
                if ("WX_PAY".equals(channel.getChannelCode())) {
                    iconUrl = "https://img.icons8.com/color/48/000000/wechat-pay.png";
                } else if ("ALI_PAY".equals(channel.getChannelCode())) {
                    iconUrl = "https://img.icons8.com/color/48/000000/alipay.png";
                }
                dto.setIconUrl(iconUrl);
                
                return dto;
            }).collect(Collectors.toList());

            return AppResult.success(channels);
        } catch (Exception e) {
            log.error("获取支付渠道列表失败: {}", e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    /**
     * 发起充值
     */
    @PostMapping("/recharge")
    @Operation(summary = "发起充值")
    public AppResult<RechargeResponseDTO> recharge(@RequestBody RechargeRequestDTO requestDTO) {
        log.info("处理充值请求: {}", requestDTO);

        try {
            RechargeResponseDTO responseDTO = rechargeService.recharge(requestDTO);
            return AppResult.success(responseDTO);
        } catch (Exception e) {
            log.error("充值失败: {}", e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.FAILED_RECHARGE);
        }
    }

    /**
     * 发起提现
     */
    @PostMapping("/withdraw")
    @Operation(summary = "发起提现")
    public AppResult<WithdrawResponseDTO> withdraw(@RequestBody WithdrawRequestDTO requestDTO) {
        log.info("处理提现请求: {}", requestDTO);

        try {
            WithdrawResponseDTO responseDTO = withdrawService.withdraw(requestDTO);
            return AppResult.success(responseDTO);
        } catch (Exception e) {
            log.error("提现失败: {}", e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.FAILED_WITHDRAW);
        }
    }

    /**
     * 查询所有充值记录
     */
    @GetMapping("/recharge/records")
    @Operation(summary = "查询所有充值记录")
    public AppResult<List<RechargeResponseDTO>> queryAllRecharge() {
        log.info("查询所有充值记录");

        try {
            // 从token中获取司机ID
            Long driverId = AppUserContext.getCurrentUserId();
            if (driverId == null) {
                return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
            }

            List<RechargeResponseDTO> responseDTOs = rechargeService.queryRechargeByDriverId(driverId);
            return AppResult.success(responseDTOs);
        } catch (Exception e) {
            log.error("查询充值记录失败: {}", e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    /**
     * 查询所有提现记录
     */
    @GetMapping("/withdraw/records")
    @Operation(summary = "查询所有提现记录")
    public AppResult<List<WithdrawResponseDTO>> queryAllWithdraw() {
        log.info("查询所有提现记录");

        try {
            // 从token中获取司机ID
            Long driverId = AppUserContext.getCurrentUserId();
            if (driverId == null) {
                return AppResult.fail(ResultCodeEnum.TOKEN_INVALID);
            }

            List<WithdrawResponseDTO> responseDTOs = withdrawService.queryWithdrawByDriverId(driverId);
            return AppResult.success(responseDTOs);
        } catch (Exception e) {
            log.error("查询提现记录失败: {}", e.getMessage(), e);
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        }
    }


}
