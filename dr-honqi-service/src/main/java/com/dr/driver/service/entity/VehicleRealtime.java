package com.dr.driver.service.entity;

import java.math.BigDecimal;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 车辆实时数据表（可按需求分区或定期归档）
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-13
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "车辆实时数据表")
public class VehicleRealtime implements Serializable {

    private static final long serialVersionUID=1L;

    @Schema(description = "记录ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "所属单位编号")
    private String tenantNo;

    @Schema(description = "车牌号码")
    private String vehNum;

    @Schema(description = "车牌颜色")
    private String licenseColor;

    @Schema(description = "设备通讯号（关联设备表 did）")
    private String deviceId;

    @Schema(description = "公司名称")
    private String companyName;

    @Schema(description = "是否报警（0:否/1:是）")
    private Integer alarm;

    @Schema(description = "高度（单位：米）")
    private Integer height;

    @Schema(description = "速度")
    private BigDecimal velocity;

    @Schema(description = "经度（WGS84坐标系）")
    private BigDecimal longitude;

    @Schema(description = "纬度（WGS84坐标系）")
    private BigDecimal latitude;

    @Schema(description = "方向角（单位：度）")
    private BigDecimal angle;

    @Schema(description = "设备最新时间")
    private LocalDateTime currentDatetime;

    @Schema(description = "是否定位（0:否/1:是）")
    private Integer locate;

    @Schema(description = "出租车状态（0:空车/1:重车）")
    private Integer taxiStatus;

    @Schema(description = "ACC状态（0:关/1:开）")
    private Integer accState;

    @Schema(description = "预约状态（0:未预约/1:已预约）")
    private Integer reserveStatus;

    @Schema(description = "营运状态（0:停运/1:运营）")
    private Integer serviceStatus;

    @Schema(description = "计价器状态（0:未锁定/1:锁定）")
    private Integer taximeterStatus;

    @Schema(description = "运输行业类型")
    private String transType;

    @Schema(description = "卫星数量")
    private Integer satellitesNum;

    @Schema(description = "温度信息（多个值用分号分隔）")
    private String temperature;

    @Schema(description = "通用报警值（按位解析）")
    private Long alarmValue;

    @Schema(description = "特定用途报警值（按位解析）")
    private Long alarm140value;

    @Schema(description = "扩展报警值（按位解析）")
    private Long alarmE40value;

    @Schema(description = "记录创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;


}
