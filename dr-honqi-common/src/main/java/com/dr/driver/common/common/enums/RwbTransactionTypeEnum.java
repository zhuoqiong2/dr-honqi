package com.dr.driver.common.common.enums;

/**
 * RWB变动类型枚举
 */
public enum RwbTransactionTypeEnum {

    /**
     * 日产出
     */
    DAILY_OUTPUT(0, "日产出"),

    /**
     * 兑换优惠券
     */
    EXCHANGE_COUPON(1, "兑换优惠券"),

    /**
     * 购买免租
     */
    BUY_FREE_DAY(2, "购买免租"),

    /**
     * 成就奖励
     */
    ACHIEVEMENT_REWARD(3, "成就奖励"),

    /**
     * 里程挖矿产出
     */
    MILEAGE_OUTPUT(5, "里程挖矿产出"),

    /**
     * POS挖矿产出
     */
    POS_OUTPUT(6, "POS挖矿产出"),

    /**
     * 换电奖励产出
     */
    BATTERY_SWAP_OUTPUT(7, "换电奖励产出"),

    /**
     * 其他
     */
    OTHER(99, "其他");

    private final int code;
    private final String message;

    RwbTransactionTypeEnum(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    /**
     * 根据代码获取枚举
     */
    public static RwbTransactionTypeEnum getByCode(int code) {
        for (RwbTransactionTypeEnum type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        return null;
    }
}