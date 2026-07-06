package com.dr.driver.service.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 车辆订单报警明细表
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-29
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "车辆订单报警明细表")
public class DriverVehicleOrderAlarmDetail implements Serializable {

    private static final long serialVersionUID=1L;

    @Schema(description = "报警ID")
    private Long id;

    @Schema(description = "订单ID")
    private Long orderId;

    @Schema(description = "平台报警编码")
    private String platAlarmCode;

    @Schema(description = "车牌号")
    private String vehNum;

    @Schema(description = "报警类型")
    private Integer alarmType;

    @Schema(description = "报警类型名称")
    private String alarmTypeName;

    @Schema(description = "报警时间")
    private LocalDateTime alarmTime;

    @Schema(description = "报警纬度")
    private Double latitude;

    @Schema(description = "报警经度")
    private Double longitude;

    @Schema(description = "报警速度")
    private Integer speed;

    @Schema(description = "角度")
    private Integer angle;

    @Schema(description = "报警附件列表")
    private List<AlarmFile> alarmFiles;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;

    /**
     * 报警附件类
     */
    @Data
    public static class AlarmFile implements Serializable {

        private static final long serialVersionUID=1L;

        @Schema(description = "文件类型（0-音视频，1-音频，2-视频,03—记录文件，04—图片，05-其它）")
        private Integer dataType;

        @Schema(description = "相对地址")
        private String relativePath;

        @Schema(description = "文件名称")
        private String fileName;

        @Schema(description = "文件的完整路径")
        private String url;

        @Schema(description = "平台报警编码")
        private String platAlarmCode;

        @Schema(description = "FTP服务API")
        private String ftpServiceAPI;
    }

}