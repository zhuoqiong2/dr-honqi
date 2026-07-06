package com.dr.driver.service.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.dr.driver.common.common.dto.request.app.AppNfcClockRequest;
import com.dr.driver.common.common.dto.request.app.AppResult;
import com.dr.driver.common.common.dto.response.app.NfcRecordResponse;

/**
 * NFC打卡Service
 */
public interface DriverNfcClockService {

    /**
     * NFC打卡
     * @param driverId 司机ID
     * @param request 请求参数
     * @return 结果
     */
    AppResult<Void> clockIn(Long driverId, AppNfcClockRequest request);

    /**
     * 查询司机的NFC打卡记录
     * @param driverId 司机ID
     * @param page 页码
     * @param size 每页数量
     * @return 分页结果
     */
    AppResult<IPage<NfcRecordResponse>> getNfcRecordList(Long driverId, Integer page, Integer size);
}