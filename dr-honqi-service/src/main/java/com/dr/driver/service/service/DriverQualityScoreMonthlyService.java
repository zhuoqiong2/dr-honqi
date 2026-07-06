package com.dr.driver.service.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.common.common.dto.DriverQualityScoreMonthlyDTO;
import com.dr.driver.service.entity.DriverQualityScoreMonthly;

import java.math.BigDecimal;
import java.util.List;

/**
 * 司机月度素质评分 Service
 */
public interface DriverQualityScoreMonthlyService extends IService<DriverQualityScoreMonthly> {

    /**
     * 计算并保存司机月度质量评分
     * @param driverId 司机ID
     * @param scoreMonth 评分月份(YYYYMM)
     * @return 是否成功
     */
    boolean calculateAndSaveMonthlySummary(Long driverId, String scoreMonth);

    DriverQualityScoreMonthly getScoreMonthlyList(Long driverId, String scoreMonth);

    /**
     * 计算司机月度素质评分的平均值
     * @param driverId 司机ID
     * @return 月度素质评分平均值
     */
    BigDecimal calculateAverageMonthlyQualityScore(Long driverId);

    /**
     * 分页查询月度素质评分列表（连表查询司机用户名）
     */
    Page<DriverQualityScoreMonthlyDTO> selectPageWithDriver(Page<DriverQualityScoreMonthlyDTO> page, String scoreMonth, String driverName);

}