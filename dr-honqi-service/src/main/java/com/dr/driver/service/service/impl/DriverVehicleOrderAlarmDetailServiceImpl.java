package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.service.entity.DriverVehicleOrderAlarmDetail;
import com.dr.driver.service.mapper.DriverVehicleOrderAlarmDetailMapper;
import com.dr.driver.service.service.DriverVehicleOrderAlarmDetailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * <p>
 * 车辆订单报警明细服务实现类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-29
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverVehicleOrderAlarmDetailServiceImpl extends ServiceImpl<DriverVehicleOrderAlarmDetailMapper, DriverVehicleOrderAlarmDetail> implements DriverVehicleOrderAlarmDetailService {

    private final DriverVehicleOrderAlarmDetailMapper driverVehicleOrderAlarmDetailMapper;

    @Override
    public boolean saveBatchAlarms(List<DriverVehicleOrderAlarmDetail> alarms) {
        if (alarms == null || alarms.isEmpty()) {
            return true;
        }
        try {
            int result = driverVehicleOrderAlarmDetailMapper.batchInsertAlarms(alarms);
            log.info("批量保存报警记录成功，数量: {}", result);
            return result > 0;
        } catch (Exception e) {
            log.error("批量保存报警记录失败: {}", e.getMessage(), e);
            return false;
        }
    }

    @Override
    public List<Map<String, Object>> getAlarmsByCondition(Map<String, Object> params) {
        try {
            // 处理车牌号参数
            String vehNum = (String) params.get("vehNum");
            if (vehNum != null && !vehNum.isEmpty()) {
                List<String> vehNumList = Arrays.asList(vehNum.split(","));
                params.put("vehNumList", vehNumList);
            }

            // 处理报警类型参数
            String alarmTypes = (String) params.get("alarmTypes");
            if (alarmTypes != null && !alarmTypes.isEmpty()) {
                List<Integer> alarmTypeList = new ArrayList<>();
                for (String type : alarmTypes.split(",")) {
                    try {
                        alarmTypeList.add(Integer.parseInt(type));
                    } catch (NumberFormatException e) {
                        log.warn("报警类型格式错误: {}", type);
                    }
                }
                params.put("alarmTypeList", alarmTypeList);
            }

            List<Map<String, Object>> result = driverVehicleOrderAlarmDetailMapper.selectAlarmsByCondition(params);
            log.info("根据条件查询报警记录成功，数量: {}", result.size());
            return result;
        } catch (Exception e) {
            log.error("根据条件查询报警记录失败: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    @Override
    public int calculateAlarmDeduction(Long driverId, String yearMonth) {
        try {
            // 解析年月，获取开始和结束时间
            String startTime = yearMonth.substring(0, 4) + "-" + yearMonth.substring(4) + "-01 00:00:00";
            String endTime = getNextMonthFirstDay(yearMonth);

            // 查询报警统计
            List<Map<String, Object>> alarmCounts = driverVehicleOrderAlarmDetailMapper
                    .selectAlarmCountByDriverAndMonth(driverId, startTime, endTime);

            if (alarmCounts == null || alarmCounts.isEmpty()) {
                return 0;
            }

            // 计算扣分
            int totalDeduction = 0;
            for (Map<String, Object> alarm : alarmCounts) {
                // 处理 alarmType 可能是 String 或 Integer 的情况
                Object alarmTypeObj = alarm.get("alarmType");
                Integer alarmType = null;
                if (alarmTypeObj != null) {
                    if (alarmTypeObj instanceof Integer) {
                        alarmType = (Integer) alarmTypeObj;
                    } else if (alarmTypeObj instanceof String) {
                        try {
                            alarmType = Integer.parseInt((String) alarmTypeObj);
                        } catch (NumberFormatException e) {
                            log.warn("报警类型格式错误: {}", alarmTypeObj);
                        }
                    }
                }
                String alarmTypeName = (String) alarm.get("alarmTypeName");
                Long count = ((Number) alarm.get("alarmCount")).longValue();

                int deduction = getDeductionByAlarmType(alarmType, alarmTypeName, count);
                totalDeduction += deduction;

                log.debug("司机 {} 报警类型: {} ({}), 次数: {}, 扣分: {}",
                        driverId, alarmTypeName, alarmType, count, deduction);
            }

            log.info("司机 {} 月份 {} 报警扣分总计: {}", driverId, yearMonth, totalDeduction);
            return totalDeduction;
        } catch (Exception e) {
            log.error("统计司机 {} 报警扣分失败: {}", driverId, e.getMessage(), e);
            return 0;
        }
    }

    /**
     * 根据报警类型获取扣分
     * 只保留以下两种有效报警类型：
     * - 101002 接打电话: -3分/次
     * - 101003 抽烟: -3分/次
     */
    private int getDeductionByAlarmType(Integer alarmType, String alarmTypeName, long count) {
        if (alarmType == null && alarmTypeName == null) {
            return 0;
        }

        // 101002 接打电话
        if (alarmType != null && (alarmType == 101002 || alarmType == 101002)) {
            return (int) (count * 3);
        }
        // 101003 抽烟
        if (alarmType != null && (alarmType == 101003 || alarmType == 101003)) {
            return (int) (count * 3);
        }

        // 也支持通过名称匹配
        if (alarmTypeName != null) {
            String name = alarmTypeName.toLowerCase();
            // 接打电话
            if (name.contains("接打电话") || name.contains("打电话") || name.contains("phone")) {
                return (int) (count * 3);
            }
            // 抽烟
            if (name.contains("抽烟") || name.contains("吸烟") || name.contains("smoke")) {
                return (int) (count * 3);
            }
        }

        return 0;
    }

    /**
     * 获取下月第一天
     */
    private String getNextMonthFirstDay(String yearMonth) {
        try {
            int year = Integer.parseInt(yearMonth.substring(0, 4));
            int month = Integer.parseInt(yearMonth.substring(4, 6));

            if (month == 12) {
                return (year + 1) + "-01-01 00:00:00";
            } else {
                return String.format("%d-%02d-01 00:00:00", year, month + 1);
            }
        } catch (Exception e) {
            log.warn("解析年月失败: {}", yearMonth);
            // 默认返回下月底
            return yearMonth.substring(0, 4) + "-" + yearMonth.substring(4, 6) + "-31 23:59:59";
        }
    }

}
