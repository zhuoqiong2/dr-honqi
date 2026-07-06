package com.dr.driver.admin.dto;

/**
 * 定时任务执行类型枚举
 */
public enum ExecuteType {
    RANGE,       // 范围执行（startTime + endTime）
    SINGLE_DAY,  // 单日执行（只有startTime）
    NORMAL       // 普通执行（只有driverIds或scoreMonth）
}