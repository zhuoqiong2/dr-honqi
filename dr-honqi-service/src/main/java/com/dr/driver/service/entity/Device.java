package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.TableId;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 设备信息表
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-13
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "设备信息表")
public class Device implements Serializable {

    private static final long serialVersionUID=1L;

    @Schema(description = "设备ID")
    @TableId(value = "did", type = IdType.AUTO)
    private String did;

    @Schema(description = "车辆ID（关联车辆表）")
    private String vid;

    @Schema(description = "SIM卡号")
    private String simPhone;

    @Schema(description = "车辆绑定日期")
    private LocalDate vPDate;

    @Schema(description = "设备型号")
    private String modelNo;

    @Schema(description = "前摄像头（0:无/1:有）")
    private Boolean cam1;

    @Schema(description = "司机摄像头（0:无/1:有）")
    private Boolean cam2;

    @Schema(description = "车内摄像头（0:无/1:有）")
    private Boolean cam3;

    @Schema(description = "后摄像头（0:无/1:有）")
    private Boolean cam4;

    @Schema(description = "首次运行日期")
    private LocalDate opDate;

    @Schema(description = "安装日期")
    private LocalDate installD;

    @Schema(description = "拆除日期（null 表示未拆除）")
    private LocalDate removalD;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;


}
