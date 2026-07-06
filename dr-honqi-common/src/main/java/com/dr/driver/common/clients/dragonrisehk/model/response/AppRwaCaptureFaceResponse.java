package com.dr.driver.common.clients.dragonrisehk.model.response;

import lombok.Data;

import java.io.Serializable;

/**
 * App服务-RWA人脸抓拍响应
 */
@Data
public class AppRwaCaptureFaceResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 执行结果，0：执行成功
     */
    private Integer result;

    /**
     * 结果信息
     */
    private ResultMessage resultMessage;

    @Data
    public static class ResultMessage implements Serializable {
        private static final long serialVersionUID = 1L;

        /**
         * 车牌号
         */
        private String vid;

        /**
         * 时间戳
         */
        private String time_s;

        /**
         * 最新照片的存储地址
         */
        private String path;
    }
}
