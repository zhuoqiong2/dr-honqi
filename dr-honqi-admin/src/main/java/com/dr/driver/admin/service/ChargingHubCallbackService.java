package com.dr.driver.admin.service;

import com.dr.driver.common.clients.CommonResponse;

/**
 * ChargingHub回调服务接口
 */
public interface ChargingHubCallbackService {

    /**
     * 处理优惠券状态变更回调
     */
    CommonResponse<String> handleCouponStatusCallback(String couponId, String referenceId, String status,
                                               Long modifiedTs, Long timestamp, String checksum);
}