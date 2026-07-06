package com.dr.driver.common.clients.dragonrisehk.model.request;

import lombok.Data;

import java.io.Serializable;

/**
 * 车载计价器请求
 */
@Data
public class AppPosMeterRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 车牌号
     */
    private String vid;

    /**
     * 开始时间
     */
    private String st_t;

    /**
     * 结束时间
     */
    private String end_t;
}