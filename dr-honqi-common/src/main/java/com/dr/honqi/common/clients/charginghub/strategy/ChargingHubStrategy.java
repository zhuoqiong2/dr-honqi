package com.dr.honqi.common.clients.charginghub.strategy;

import com.dr.honqi.common.clients.CommonResponse;

/**
 * 充电中心(Charging Hub) API策略接口
 * @param <REQ> 请求参数类型
 * @param <RES> 响应结果类型
 */
public interface ChargingHubStrategy<REQ, RES> {

    /**
     * 执行API调用
     */
    CommonResponse<RES> invoke(REQ request);
}
