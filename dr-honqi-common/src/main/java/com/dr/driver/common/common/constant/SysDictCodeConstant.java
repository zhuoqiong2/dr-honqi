package com.dr.driver.common.common.constant;

/**
 * 字典表常量类
 * 用于统一管理字典编码 dict_code
 */
public class SysDictCodeConstant {

    // ==================== RWB相关字典 ====================

    /**
     * RWB每日兑换电量度数
     */
    public static final String RWB_EXCHANGE_KWH = "RWB_EXCHANGE_KWH";

    /**
     * RWB每日兑换次数限制
     */
    public static final String RWB_EXCHANGE_DAILY_LIMIT = "RWB_EXCHANGE_DAILY_LIMIT";

    /**
     * RWB兑换优惠券过期时间（小时）
     */
    public static final String RWB_EXCHANGE_EXPIRE_HOURS = "RWB_EXCHANGE_EXPIRE_HOURS";

    /**
     * RWB优惠券每日换电次数限制
     */
    public static final String RWB_USE_COUPON_DAILY_LIMIT = "RWB_USE_COUPON_DAILY_LIMIT";

    // ==================== 每日任务目标字典 ====================

    /**
     * 每日任务目标-行驶里程(km)
     */
    public static final String DAILY_TARGET_MILEAGE = "DAILY_TARGET_MILEAGE";

    /**
     * 每日任务目标-POS交易笔数
     */
    public static final String DAILY_TARGET_POS_COUNT = "DAILY_TARGET_POS_COUNT";

    /**
     * 每日任务目标-POS交易金额(HKD)
     */
    public static final String DAILY_TARGET_POS_AMOUNT = "DAILY_TARGET_POS_AMOUNT";

    /**
     * 每日任务目标-换电次数
     */
    public static final String DAILY_TARGET_BATTERY_SWAP = "DAILY_TARGET_BATTERY_SWAP";

    /**
     * 每日任务目标-车厢环境评分
     */
    public static final String DAILY_TARGET_ENVIRONMENT_SCORE = "DAILY_TARGET_ENVIRONMENT_SCORE";

    /**
     * 每日任务目标-安全驾驶评分
     */
    public static final String DAILY_TARGET_SAFE_DRIVING_SCORE = "DAILY_TARGET_SAFE_DRIVING_SCORE";

    // ==================== 其他字典 ====================
    // 如有新字典请在此处添加...

    // ==================== ChargingHub配额查询字典 ====================

    /**
     * ChargingHub配额查询类型（KW值，多个用逗号分隔，如"10,20,30"）
     */
    public static final String CHARGING_HUB_QUOTA_KW_VALUES = "CHARGING_HUB_QUOTA_KW_VALUES";

    // ==================== 质素评分配置字典 ====================

    /**
     * 全勤标准(天/月)
     */
    public static final String FULL_ATTENDANCE_STANDARD = "FULL_ATTENDANCE_STANDARD";

    /**
     * 换电加分-高门槛阈值
     */
    public static final String POWER_STATION_THRESHOLD_HIGH = "POWER_STATION_THRESHOLD_HIGH";

    /**
     * 换电加分-中门槛阈值
     */
    public static final String POWER_STATION_THRESHOLD_MID = "POWER_STATION_THRESHOLD_MID";

    /**
     * 换电加分-高分(>=50且charge=0)
     */
    public static final String POWER_STATION_BONUS_HIGH = "POWER_STATION_BONUS_HIGH";

    /**
     * 换电加分-中分(>=30且charge=0)
     */
    public static final String POWER_STATION_BONUS_MID = "POWER_STATION_BONUS_MID";

    /**
     * 换电加分-保底(>0且charge=0)
     */
    public static final String POWER_STATION_BONUS_MIN = "POWER_STATION_BONUS_MIN";

    // ==================== 出勤配置字典 ====================

    /**
     * 出勤门槛：达到该里程(km)算一次出勤
     */
    public static final String WORK_DAY_MILEAGE_THRESHOLD = "WORK_DAY_MILEAGE_THRESHOLD";
}
