package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.service.entity.DriverRwaFaceComparisonRecord;
import com.dr.driver.common.common.dto.PageDTO;

/**
 * RWA人脸比较记录服务接口
 */
public interface DriverRwaFaceComparisonRecordService extends IService<DriverRwaFaceComparisonRecord> {

    /**
     * 分页查询人脸比较记录
     * @param pageDTO 分页参数
     * @param vid 车牌号（可选）
     * @param matchStatus 匹配状态（可选）
     * @return 分页结果
     */
    PageDTO<DriverRwaFaceComparisonRecord> pageQuery(PageDTO<DriverRwaFaceComparisonRecord> pageDTO, String vid, Integer matchStatus);

    /**
     * 保存人脸比较记录
     * @param record 记录信息
     * @return 是否保存成功
     */
    boolean saveRecord(DriverRwaFaceComparisonRecord record);
}
