package com.dr.driver.common.common.dto.response.app;

import lombok.Data;

/**
 * 免租配置项响应
 */
@Data
public class FreeDayConfigResponse {

    /**
     * 商品等级
     */
    private Integer dayId;

    /**
     * 消耗RWB数量
     */
    private Long rwbAmount;

    /**
     * 免租天数
     */
    private Integer freeDays;

    /**
     * 标题
     */
    private String title;
}