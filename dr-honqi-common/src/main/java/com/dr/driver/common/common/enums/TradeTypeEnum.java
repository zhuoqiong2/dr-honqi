package com.dr.driver.common.common.enums;

/**
 * 交易类型枚举
 */
public enum TradeTypeEnum {
    
    /**
     * 充值
     */
    RECHARGE(0, "充值"),
    
    /**
     * 提现
     */
    WITHDRAW(1, "提现"),
    
    /**
     * 消费
     */
    CONSUMPTION(2, "消费"),
    
    /**
     * 租车付款
     */
    RENTAL_PAYMENT(3, "租车付款"),
    
    /**
     * 退款
     */
    REFUND(4, "退款");

    
    private final int code;
    private final String message;
    
    TradeTypeEnum(int code, String message) {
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
    public static TradeTypeEnum getByCode(int code) {
        for (TradeTypeEnum type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        return null;
    }
}