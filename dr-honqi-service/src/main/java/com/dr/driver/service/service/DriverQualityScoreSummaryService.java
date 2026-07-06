package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dr.driver.service.entity.DriverQualityScoreSummary;

import java.math.BigDecimal;
import java.util.List;

/**
 * 素质评分综合表服务接口
 */
public interface DriverQualityScoreSummaryService extends IService<DriverQualityScoreSummary> {

    /**
     * 根据司机ID和日期获取日素质评分摘要
     * @param driverId 司机ID
     * @param calculateDate 日期，格式YYYY-MM-DD
     * @return 素质评分摘要
     */
    DriverQualityScoreSummary getByDriverIdAndDate(Long driverId, String calculateDate);

    /**
     * 根据司机ID获取日素质评分摘要列表
     * @param driverId 司机ID
     * @return 日素质评分摘要列表
     */
    List<DriverQualityScoreSummary> listByDriverId(Long driverId);

    /**
     * 分页获取日素质评分摘要列表
     * @param page 分页对象
     * @param calculateDate 日期，格式YYYY-MM-DD
     * @param driverName 司机姓名
     * @return 分页结果
     */
    IPage<DriverQualityScoreSummary> pageByDate(Page<DriverQualityScoreSummary> page, String calculateDate, String driverName);

    /**
     * 计算并更新日素质评分摘要
     * @param driverId 司机ID
     * @param calculateDate 日期，格式YYYY-MM-DD
     * @return 是否成功
     */
    boolean calculateAndUpdateDailySummary(Long driverId, String calculateDate);

    /**
     * 获取司机的历史素质评分记录数
     * @param driverId 司机ID
     * @return 历史评分记录数
     */
    int getHistoryScoreCount(Long driverId);

    /**
     * 获取司机的总素质评分（从注册到当前的天数平均）
     * @param driverId 司机ID
     * @return 总素质评分
     */
    BigDecimal calculateAverageTotalQualityScore(Long driverId);

}
