package com.dr.driver.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dr.driver.service.entity.DriverRwaFaceComparisonRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * RWA人脸比较记录Mapper
 */
@Mapper
public interface DriverRwaFaceComparisonRecordMapper extends BaseMapper<DriverRwaFaceComparisonRecord> {

    /**
     * 批量检查多个司机指定日期范围是否有人脸识别记录
     * @param driverIds 司机ID列表
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return Map<司机ID, 是否有人脸识别>
     */
    Map<Long, Boolean> batchHasFaceRecognitionByDriverIdsAndDateRange(@Param("driverIds") List<Long> driverIds,
                                                                        @Param("startTime") LocalDateTime startTime,
                                                                        @Param("endTime") LocalDateTime endTime);
}
