package com.dr.driver.common.common.constant;

public class RedissonDistributedConstant {

    /**
     * 司机钱包操作锁键
     * 格式: driver:wallet:lock:{driverId}
     */
    public static final String DRIVER_WALLET_LOCK_KEY = "driver:wallet:lock:%d";


    /**
     * 车辆状态操作锁键
     * 格式: vehicle:status:lock:{vehicleId}
     */
    public static final String VEHICLE_STATUS_LOCK_KEY = "vehicle:status:lock:%d";

    /**
     * NFC打卡操作锁键
     * 格式: nfc:clock:driver:{driverId}:vehicle:{vehicleId}
     */
    public static final String NFC_CLOCK_LOCK_KEY = "nfc:clock:driver:%d:vehicle:%d";

    /**
     * RWB发放操作锁键
     * 格式: rwb:distribute:{driverId}
     */
    public static final String RWB_DISTRIBUTE_LOCK_KEY = "rwb:distribute:%d";

    /**
     * RWB兑换优惠券操作锁键（定时任务全局锁）
     */
    public static final String RWB_EXCHANGE_LOCK_KEY = "rwb:exchange:coupon:daily";

    /**
     * 司机RWB兑换操作锁键
     * 格式: driver:rwb:exchange:{driverId}
     */
    public static final String DRIVER_RWB_EXCHANGE_LOCK_KEY = "driver:rwb:exchange:%d";

    /**
     * RWB结算操作锁键
     * 格式: rwb:settlement:{driverId}:{date}
     */
    public static final String RWB_SETTLEMENT_LOCK_KEY = "rwb:settlement:%d:%s";

    /**
     * 免租购买操作锁键
     * 格式: driver:freeday:buy:{driverId}:{dayLevel}
     */
    public static final String DRIVER_FREE_DAY_BUY_LOCK_KEY = "driver:freeday:buy:%d:%d";
}
