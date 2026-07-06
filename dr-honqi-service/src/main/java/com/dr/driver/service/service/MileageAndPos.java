package com.dr.driver.service.service;

import java.math.BigDecimal;

/**
 * 里程和POS计算结果
 */
public class MileageAndPos {
    private BigDecimal mileage;
    private BigDecimal posAmount;
    private Integer posCount;
    private BigDecimal cashAmount;
    private Integer cashCount;

    public MileageAndPos(BigDecimal mileage, BigDecimal posAmount, Integer posCount, BigDecimal cashAmount, Integer cashCount) {
        this.mileage = mileage;
        this.posAmount = posAmount;
        this.posCount = posCount;
        this.cashAmount = cashAmount;
        this.cashCount = cashCount;
    }

    public BigDecimal getMileage() { return mileage; }
    public BigDecimal getPosAmount() { return posAmount; }
    public Integer getPosCount() { return posCount; }
    public BigDecimal getCashAmount() { return cashAmount; }
    public Integer getCashCount() { return cashCount; }
}