package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.service.entity.DriverVehicleOrderAlarmDetail;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 车辆订单报警明细服务接口
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-29
 */
public interface DriverVehicleOrderAlarmDetailService extends IService<DriverVehicleOrderAlarmDetail> {

    /**
     * 批量保存报警记录
     * @param alarms 报警记录列表
     * @return 是否保存成功
     */
    boolean saveBatchAlarms(List<DriverVehicleOrderAlarmDetail> alarms);

    /**
     * 根据条件查询报警记录
     * @param params 查询参数
     * @return 报警记录列表
     */
    List<Map<String, Object>> getAlarmsByCondition(Map<String, Object> params);

    /**
     * 统计司机指定月份的报警扣分
     * 根据报警类型计算扣分：
     * - 超速: -3分/次
     * - 急煞: -2分/次
     * - 急弯: -1分/次
     * - 事故: -10分/次
     *
     * @param driverId 司机ID
     * @param yearMonth 年月，格式YYYYMM
     * @return 扣分总分
     */
    int calculateAlarmDeduction(Long driverId, String yearMonth);

}
