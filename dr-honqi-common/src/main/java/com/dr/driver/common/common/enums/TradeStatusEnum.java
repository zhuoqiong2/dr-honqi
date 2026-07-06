package com.dr.driver.common.common.enums;

/**
 * 交易状态枚举
 */
public enum TradeStatusEnum {
    
    /**
     * 待处理/待支付
     */
    PENDING(0, "待处理"),
    
    /**
     * 成功
     */
    SUCCESS(1, "成功"),
    
    /**
     * 失败
     */
    FAILED(2, "失败");
    
    private final int code;
    private final String message;
    
    TradeStatusEnum(int code, String message) {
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
    public static TradeStatusEnum getByCode(int code) {
        for (TradeStatusEnum status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return null;
    }
}