package com.dr.driver.common.common.dto.response.app;

import lombok.Data;

/**
 * 免租余额响应
 */
@Data
public class FreeDayBalanceResponse {

    /**
     * 可用天数
     */
    private Integer availableDays;
}