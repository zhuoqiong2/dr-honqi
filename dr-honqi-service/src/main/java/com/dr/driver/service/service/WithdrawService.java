package com.dr.driver.service.service;

import com.dr.driver.service.dto.WithdrawRequestDTO;
import com.dr.driver.service.dto.WithdrawResponseDTO;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 提现服务接口
 */
public interface WithdrawService {

    /**
     * 发起提现
     * @param requestDTO 提现请求参数
     * @return 提现响应
     */
    WithdrawResponseDTO withdraw(WithdrawRequestDTO requestDTO);

    /**
     * 查询提现记录
     * @param withdrawNo 提现单号
     * @return 提现记录详情
     */
    WithdrawResponseDTO queryWithdraw(String withdrawNo);

    /**
     * 按时间范围查询提现记录
     * @param driverId 司机ID
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 提现记录列表
     */
    List<WithdrawResponseDTO> queryWithdrawByTimeRange(Long driverId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 根据司机ID查询所有提现记录
     * @param driverId 司机ID
     * @return 提现记录列表
     */
    List<WithdrawResponseDTO> queryWithdrawByDriverId(Long driverId);

    /**
     * 处理提现回调
     * @param channelCode 支付通道编码
     * @param callbackData 回调数据
     * @return 回调处理结果
     */
    boolean handleWithdrawCallback(String channelCode, String callbackData);

}
