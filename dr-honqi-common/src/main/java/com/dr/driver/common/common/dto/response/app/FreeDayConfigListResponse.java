package com.dr.driver.common.common.dto.response.app;

import lombok.Data;

import java.util.List;

/**
 * 免租配置列表响应
 */
@Data
public class FreeDayConfigListResponse {

    private List<FreeDayConfigResponse> list;
}