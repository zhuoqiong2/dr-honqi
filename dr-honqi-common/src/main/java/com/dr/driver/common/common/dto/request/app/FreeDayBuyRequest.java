package com.dr.driver.common.common.dto.request.app;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 免租购买请求
 */
@Data
public class FreeDayBuyRequest {

    /**
     * 配置ID
     */
    @NotNull(message = "configId不能为空")
    private Long configId;
}