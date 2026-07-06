package com.dr.driver.common.clients.dragonrisehk.model.request;

import lombok.Data;

import java.io.Serializable;

/**
 * App服务-RWA人脸抓拍请求
 */
@Data
public class AppRwaCaptureFaceRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private String plate;
    private Long timestamp;
}
