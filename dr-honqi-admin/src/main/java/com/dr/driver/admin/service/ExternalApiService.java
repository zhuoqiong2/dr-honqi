package com.dr.driver.admin.service;

import com.dr.driver.common.common.dto.request.admin.AddVehicleRequest;
import com.dr.driver.common.common.dto.response.admin.AddVehicleResponse;

/**
 * 外部API服务接口
 */
public interface ExternalApiService {

    /**
     * 添加车辆
     * @param request 添加车辆请求参数
     * @return 添加车辆响应参数
     */
    AddVehicleResponse addVehicle(AddVehicleRequest request);
}
