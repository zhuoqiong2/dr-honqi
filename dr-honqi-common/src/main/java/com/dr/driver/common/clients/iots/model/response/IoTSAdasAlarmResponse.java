package com.dr.driver.common.clients.iots.model.response;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * IoT设备服务-ADAS报警响应
 */
@Data
public class IoTSAdasAlarmResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 结果状态，1-成功，0-失败
     */
    private Integer resultState;

    /**
     * 结果消息
     */
    private String resultMessage;

    /**
     * 总记录数
     */
    private Integer totalRows;

    /**
     * 报警记录列表
     */
    private List<AlarmRecord> resultData;

    /**
     * 报警记录
     */
    @Data
    public static class AlarmRecord implements Serializable {

        private static final long serialVersionUID = 1L;

        /**
         * 平台报警编码
         */
        private String platAlarmCode;

        /**
         * 报警类型
         */
        private Integer alarmType;

        /**
         * 报警类型名称
         */
        private String alarmTypeName;

        /**
         * 报警时间
         */
        private String alarmTime;

        /**
         * 报警纬度
         */
        private Double latitude;

        /**
         * 报警经度
         */
        private Double longitude;

        /**
         * 报警速度
         */
        private Integer speed;

        /**
         * 角度
         */
        private Integer angle;

        /**
         * 报警附件列表
         */
        private List<AlarmFile> alarmFiles;

        /**
         * 车牌号
         */
        private String vehNum;

    }

    /**
     * 报警附件
     */
    @Data
    public static class AlarmFile implements Serializable {

        private static final long serialVersionUID = 1L;

        /**
         * 文件类型（0-音视频，1-音频，2-视频,03—记录文件，04—图片，05-其它）
         */
        private Integer dataType;

        /**
         * 相对地址
         */
        private String relativePath;

        /**
         * 文件名称
         */
        private String fileName;

        /**
         * 文件的完整路径
         */
        private String url;

        /**
         * 平台报警编码
         */
        private String platAlarmCode;

        /**
         * FTP服务API
         */
        private String ftpServiceAPI;

    }
}
