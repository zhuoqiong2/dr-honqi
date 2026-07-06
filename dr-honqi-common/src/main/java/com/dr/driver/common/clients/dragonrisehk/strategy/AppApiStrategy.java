package com.dr.driver.common.clients.dragonrisehk.strategy;

import com.dr.driver.common.clients.CommonResponse;

/**
 * App服务 API策略接口
 * @param <REQ> 请求参数类型
 * @param <RES> 响应结果类型
 */
public interface AppApiStrategy<REQ, RES> {

    /**
     * 执行API调用
     */
    CommonResponse<RES> invoke(REQ request);
}
