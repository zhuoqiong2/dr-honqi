package com.dr.driver.common.common.dto.request.external;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 外部API订单查询请求
 */
@Data
public class ExternalOrderRequest {

    /**
     * 开始日期 (YYYY-MM-DD)
     */
    @NotBlank(message = "startTime不能为空")
    private String startTime;

    /**
     * 结束日期 (YYYY-MM-DD)
     */
    @NotBlank(message = "endTime不能为空")
    private String endTime;

    /**
     * 车牌号（可选）
     */
    private String vid;
}