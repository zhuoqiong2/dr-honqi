package com.dr.driver.common.clients.dragonrisehk.model.request;

import lombok.Data;

import java.io.Serializable;

/**
 * App服务-历史轨迹数据查询请求
 */
@Data
public class AppHistoricalDataRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private String plate;
    private String startTime;
    private String endTime;
}
