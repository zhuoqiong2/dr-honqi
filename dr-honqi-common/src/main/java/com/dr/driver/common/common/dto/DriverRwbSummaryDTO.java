package com.dr.driver.common.common.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.beans.BeanUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * RWB综合表DTO（用于前端展示和导出）
 */
@Data
@Schema(description = "RWB综合表DTO")
public class DriverRwbSummaryDTO {

    @ExcelProperty("主键ID")
    @Schema(description = "主键ID")
    private Long id;

    @ExcelProperty("司机ID")
    @Schema(description = "司机ID")
    private Long driverId;

    @ExcelProperty("计算日期")
    @Schema(description = "计��日期")
    private String calculateDate;

    @ExcelProperty("开始计算时间")
    @Schema(description = "开始计算时间")
    private String calcStartTime;

    @ExcelProperty("结束计算时间")
    @Schema(description = "结束计算时间")
    private String calcEndTime;

    @ExcelProperty("司机姓名")
    @Schema(description = "司机姓名")
    private String driverName;

    @ExcelProperty("司机电话")
    @Schema(description = "司机电话")
    private String driverPhone;

    @ExcelProperty("里程挖矿RWB")
    @Schema(description = "里程挖矿RWB")
    private Integer mileageMiningRwb;

    @ExcelProperty("POS交易挖矿RWB")
    @Schema(description = "POS交易挖矿RWB")
    private Integer posMiningRwb;

    @ExcelProperty("换电站奖励RWB")
    @Schema(description = "换电站奖励RWB")
    private Integer batterySwapRewardRwb;

    @ExcelProperty("成就奖励RWB")
    @Schema(description = "成就奖励RWB")
    private Integer achievementRewardRwb;

    @ExcelProperty("连续工作加成RWB")
    @Schema(description = "连续工作加成RWB")
    private Integer continuousWorkBonusRwb;

    @ExcelProperty("当月总产出RWB")
    @Schema(description = "当月总产出RWB")
    private BigDecimal totalOutputRwb;

    @ExcelProperty("当月总收益RWB")
    @Schema(description = "当月总收益RWB")
    private BigDecimal totalIncomeRwb;

    @ExcelProperty("等级倍率")
    @Schema(description = "等级倍率")
    private BigDecimal levelMultiplier;

    @ExcelProperty("质素系数")
    @Schema(description = "质素系数")
    private BigDecimal qualityCoefficient;

    @ExcelProperty("昨日总RWB")
    @Schema(description = "昨日总RWB")
    private BigDecimal lastDayRwb;

    @ExcelProperty("充电次数")
    @Schema(description = "充电次数")
    private Integer chargeCount;

    @ExcelProperty("换电次数")
    @Schema(description = "换电次数")
    private Integer swapCount;

    @ExcelProperty("充电金额")
    @Schema(description = "充电金额")
    private BigDecimal chargeAmount;

    @ExcelProperty("换电金额")
    @Schema(description = "换电金额")
    private BigDecimal swapAmount;

    @ExcelProperty("里程（公里）")
    @Schema(description = "里程（公里）")
    private BigDecimal mileage;

    @ExcelProperty("POS金额")
    @Schema(description = "POS金额")
    private BigDecimal posAmount;

    @ExcelProperty("POS笔数")
    @Schema(description = "POS笔数")
    private Integer posCount;

    @ExcelProperty("安全驾驶评分")
    @Schema(description = "安全驾驶评分")
    private Integer safeDrivingScore;

    @ExcelProperty("车内环境评分")
    @Schema(description = "车内环境评分")
    private Integer carEnvironmentScore;

    @ExcelProperty("换电站评分")
    @Schema(description = "换电站评分")
    private Integer powerStationScore;

    @ExcelProperty("出勤活动评分")
    @Schema(description = "出勤活动评分")
    private Integer attendanceActivityScore;

    @ExcelProperty("素质总分")
    @Schema(description = "素质总分")
    private BigDecimal totalQualityScore;

    @Schema(description = "连续安全里程")
    private BigDecimal continuousSafeMileage;

    @Schema(description = "今日使用RWB")
    private BigDecimal todayUsedRwb;

    @Schema(description = "现金总额")
    private BigDecimal totalCashAmount;

    @Schema(description = "出勤次数")
    private Integer workCount;

    /**
     * 从DriverRwbSummary实体转换
     */
    public static DriverRwbSummaryDTO fromEntity(Object entity) {
        if (entity == null) {
            return null;
        }
        try {
            DriverRwbSummaryDTO dto = new DriverRwbSummaryDTO();
            BeanUtils.copyProperties(entity, dto);

            // 手动处理时间字段转换（因为类型不同）
            try {
                java.lang.reflect.Field startField = entity.getClass().getDeclaredField("calcStartTime");
                startField.setAccessible(true);
                Object startValue = startField.get(entity);
                if (startValue instanceof LocalDateTime) {
                    dto.setCalcStartTime(((LocalDateTime) startValue).toString());
                }

                java.lang.reflect.Field endField = entity.getClass().getDeclaredField("calcEndTime");
                endField.setAccessible(true);
                Object endValue = endField.get(entity);
                if (endValue instanceof LocalDateTime) {
                    dto.setCalcEndTime(((LocalDateTime) endValue).toString());
                }
            } catch (Exception ignored) {
            }

            return dto;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private static Integer getInteger(Object obj, String fieldName) {
        try {
            // 将字段名转换为getter方法名，如 mileageMiningRwb -> getMileageMiningRwb
            String methodName = "get" + capitalize(fieldName);
            Object result = obj.getClass().getMethod(methodName).invoke(obj);
            return result != null ? (Integer) result : null;
        } catch (Exception e) {
            System.out.println("getInteger error: fieldName=" + fieldName + ", methodName=get" + capitalize(fieldName) + ", error=" + e.getMessage());
            return null;
        }
    }

    private static BigDecimal getBigDecimal(Object obj, String fieldName) {
        try {
            // 将字段名转换为getter方法名，如 totalOutputRwb -> getTotalOutputRwb
            String methodName = "get" + capitalize(fieldName);
            Object result = obj.getClass().getMethod(methodName).invoke(obj);
            return result != null ? (BigDecimal) result : null;
        } catch (Exception e) {
            System.out.println("getBigDecimal error: fieldName=" + fieldName + ", methodName=get" + capitalize(fieldName) + ", error=" + e.getMessage());
            return null;
        }
    }

    private static String capitalize(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        return str.substring(0, 1).toUpperCase() + str.substring(1);
    }

    /**
     * 从Map转换为DTO
     */
    public static DriverRwbSummaryDTO fromMap(Map<String, Object> map) {
        if (map == null) {
            return null;
        }
        DriverRwbSummaryDTO dto = new DriverRwbSummaryDTO();
        dto.setId(getLong(map, "id"));
        dto.setDriverId(getLong(map, "driverId"));
        dto.setCalculateDate(getString(map, "calculateDate"));
        dto.setCalcStartTime(getString(map, "calcStartTime"));
        dto.setCalcEndTime(getString(map, "calcEndTime"));
        dto.setDriverName(getString(map, "driverName"));
        dto.setDriverPhone(getString(map, "driverPhone"));
        dto.setMileageMiningRwb(getInteger(map, "mileageMiningRwb"));
        dto.setPosMiningRwb(getInteger(map, "posMiningRwb"));
        dto.setBatterySwapRewardRwb(getInteger(map, "batterySwapRewardRwb"));
        dto.setAchievementRewardRwb(getInteger(map, "achievementRewardRwb"));
        dto.setContinuousWorkBonusRwb(getInteger(map, "continuousWorkBonusRwb"));
        dto.setTotalOutputRwb(getBigDecimal(map, "totalOutputRwb"));
        dto.setTotalIncomeRwb(getBigDecimal(map, "totalIncomeRwb"));
        dto.setLevelMultiplier(getBigDecimal(map, "levelMultiplier"));
        dto.setQualityCoefficient(getBigDecimal(map, "qualityCoefficient"));
        dto.setLastDayRwb(getBigDecimal(map, "lastDayRwb"));
        dto.setChargeCount(getInteger(map, "chargeCount"));
        dto.setSwapCount(getInteger(map, "swapCount"));
        dto.setChargeAmount(getBigDecimal(map, "chargeAmount"));
        dto.setSwapAmount(getBigDecimal(map, "swapAmount"));
        dto.setMileage(getBigDecimal(map, "mileage"));
        dto.setPosAmount(getBigDecimal(map, "posAmount"));
        dto.setPosCount(getInteger(map, "posCount"));
        dto.setSafeDrivingScore(getInteger(map, "safeDrivingScore"));
        dto.setCarEnvironmentScore(getInteger(map, "carEnvironmentScore"));
        dto.setPowerStationScore(getInteger(map, "powerStationScore"));
        dto.setAttendanceActivityScore(getInteger(map, "attendanceActivityScore"));
        dto.setTotalQualityScore(getBigDecimal(map, "totalQualityScore"));
        dto.setContinuousSafeMileage(getBigDecimal(map, "continuousSafeMileage"));
        dto.setTotalCashAmount(getBigDecimal(map, "totalCashAmount"));
        dto.setWorkCount(getInteger(map, "workCount"));
        dto.setTodayUsedRwb(getBigDecimal(map, "todayUsedRwb"));
        return dto;
    }

    private static Long getLong(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) return null;
        if (value instanceof Number) return ((Number) value).longValue();
        return Long.parseLong(value.toString());
    }

    private static Integer getInteger(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) return null;
        if (value instanceof Number) return ((Number) value).intValue();
        return Integer.parseInt(value.toString());
    }

    private static BigDecimal getBigDecimal(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) return null;
        if (value instanceof BigDecimal) return (BigDecimal) value;
        return new BigDecimal(value.toString());
    }

    private static String getString(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value == null ? null : value.toString();
    }
}