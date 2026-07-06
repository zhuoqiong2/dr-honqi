package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dr.driver.common.common.dto.response.app.DriverMonthlyStatsResponse;
import com.dr.driver.common.common.dto.response.app.DriverTodayStatsResponse;
import com.dr.driver.service.entity.DriverRwbSummary;

import java.util.Map;

import java.util.List;

/**
 * RWB综合表服务接口
 */
public interface DriverRwbSummaryService extends IService<DriverRwbSummary> {

    /**
     * 根据司机ID和日期获取日RWB摘要
     * @param driverId 司机ID
     * @param calculateDate 日期，格式YYYY-MM-DD
     * @return RWB摘要
     */
    DriverRwbSummary getByDriverIdAndDate(Long driverId, String calculateDate);

    /**
     * 根据司机ID获取日RWB摘要列表
     * @param driverId 司机ID
     * @return 日RWB摘要列表
     */
    List<DriverRwbSummary> listByDriverId(Long driverId);

    /**
     * 分页获取日RWB摘要列表
     * @param page 分页对象
     * @param calculateDate 日期，格式YYYY-MM-DD
     * @param driverName 司机姓名
     * @return 分页结果
     */
    IPage<DriverRwbSummary> pageByDate(Page<DriverRwbSummary> page, String startDate, String endDate, String driverName);

    /**
     * 分页获取RWB综合列表（关联素质评分）
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param driverName 司机姓名
     * @param excludeUsernames 排除的用户名列表
     * @param page 页码
     * @param pageSize 每页大小
     * @return 分页结果
     */
    IPage<Map<String, Object>> pageByDateWithQualityScore(Page<DriverRwbSummary> page, String startDate, String endDate, String driverName, List<String> excludeUsernames);

    /**
     * 分页获取RWB综合列表（返回实体）
     */
    IPage<DriverRwbSummary> pageByDateEntity(Page<DriverRwbSummary> page, String startDate, String endDate, String driverName, List<String> excludeUsernames);

    /**
     * 根据条件查询RWB综合列表（不分页，用于导出）
     * @param calculateDate 日期，格式YYYY-MM-DD
     * @param driverName 司机姓名
     * @return 列表结果
     */
    List<DriverRwbSummary> listByDate(String startDate, String endDate, String driverName);

    /**
     * 查询RWB综合列表用于导出（关联素质评分）
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param driverName 司机姓名
     * @param excludeUsernames 排除的用户名列表
     * @return 列表
     */
    List<Map<String, Object>> listByDateForExport(String startDate, String endDate, String driverName, List<String> excludeUsernames);

    /**
     * 根据条件查询RWB综合列表（不分页，用于导出）
     * @param calculateDate 日期，格式YYYY-MM-DD
     * @param driverName 司机姓名
     * @return 列表结果
     */
    List<DriverRwbSummary> listByDate(String calculateDate, String driverName);

    /**
     * 计算并更新日RWB摘要
     * @param driverId 司机ID
     * @param calculateDate 日期，格式YYYY-MM-DD
     * @return 是否成功
     */
    boolean calculateAndUpdateDailySummary(Long driverId, String calculateDate);


    /**
     * 获取两个月的汇总数据
     * @param driverId 司机ID
     * @return
     */
    List<DriverMonthlyStatsResponse> twoMonthlyStats(Long driverId);

    List<DriverTodayStatsResponse> toDayStatsList(Long userId);

    /**
     * 保存RWB产出（自动累加）
     * @param driverId 司机ID
     * @param calculateDate 日期，格式YYYY-MM-DD
     * @param rwbAmount RWB数量
     * @param type 类型：MILEAGE-里程挖矿, POS-POS挖矿, BATTERY_SWAP-换电奖励
     */
    void saveRwbOutput(Long driverId, String calculateDate, Integer rwbAmount, RwbOutputTypeEnum type);

    /**
     * RWB产出类型枚举
     */
    enum RwbOutputTypeEnum {
        MILEAGE, POS, BATTERY_SWAP
    }

    /**
     * 数据看板：按日期范围统计RWB数据
     */
    Map<String, Object> getRwbStatsByDateRange(String startDate, String endDate);

    /**
     * 数据看板：RWB总计
     */
    Map<String, Object> getRwbStatsTotal();
}
