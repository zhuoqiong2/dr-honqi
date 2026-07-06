package com.dr.driver.common.clients.iots.strategy;

import com.dr.driver.common.clients.CommonResponse;

/**
 * IoT设备服务(IoTS) API策略接口
 * @param <REQ> 请求参数类型
 * @param <RES> 响应结果类型
 */
public interface IoTSStrategy<REQ, RES> {

    /**
     * 执行API调用
     */
    CommonResponse<RES> invoke(REQ request);
}
