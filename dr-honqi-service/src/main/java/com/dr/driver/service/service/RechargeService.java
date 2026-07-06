package com.dr.driver.service.service;

import com.dr.driver.service.dto.RechargeRequestDTO;
import com.dr.driver.service.dto.RechargeResponseDTO;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 充值服务接口
 */
public interface RechargeService {

    /**
     * 发起充值
     * @param requestDTO 充值请求参数
     * @return 充值响应
     */
    RechargeResponseDTO recharge(RechargeRequestDTO requestDTO);

    /**
     * 查询充值记录
     * @param rechargeNo 充值单号
     * @return 充值记录详情
     */
    RechargeResponseDTO queryRecharge(String rechargeNo);

    /**
     * 按时间范围查询充值记录
     * @param driverId 司机ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 充值记录列表
     */
    List<RechargeResponseDTO> queryRechargeByTimeRange(Long driverId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 根据司机ID查询所有充值记录
     * @param driverId 司机ID
     * @return 充值记录列表
     */
    List<RechargeResponseDTO> queryRechargeByDriverId(Long driverId);

    /**
     * 处理充值回调
     * @param channelCode 支付通道编码
     * @param callbackData 回调数据
     * @return 回调处理结果
     */
    boolean handleRechargeCallback(String channelCode, String callbackData);

}
