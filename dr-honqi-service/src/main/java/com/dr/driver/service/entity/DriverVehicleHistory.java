package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 车辆历史轨迹数据表
 */
@Data
@TableName("driver_vehicle_history")
@Schema(name = "DriverVehicleHistory", description = "车辆历史轨迹数据表")
public class DriverVehicleHistory {

    /**
     * 自增主键ID
     */
    @TableId(type = IdType.AUTO)
    @Schema(description = "自增主键ID")
    private Long id;

    /**
     * 关联订单编号（可选）
     */
    @Schema(description = "关联订单编号（可选）")
    private String orderNo;

    /**
     * 车牌号码
     */
    @Schema(description = "车牌号码")
    private String vehNum;

    /**
     * GPS时间
     */
    @Schema(description = "GPS时间")
    private LocalDateTime gpsTime;

    /**
     * 速度（km/h）
     */
    @Schema(description = "速度（km/h）")
    private BigDecimal velocity;

    /**
     * 是否定位
     */
    @Schema(description = "是否定位")
    private String locate;

    /**
     * 出租车状态
     */
    @Schema(description = "出租车状态")
    private String taxiStatus;

    /**
     * ACC状态
     */
    @Schema(description = "ACC状态")
    private String accState;

    /**
     * 角度
     */
    @Schema(description = "角度")
    private String angle;

    /**
     * 报警状态
     */
    @Schema(description = "报警状态")
    private String alarm;

    /**
     * 里程（km）
     */
    @Schema(description = "里程（km）")
    private BigDecimal mileage;

    /**
     * 经度（WGS84）
     */
    @Schema(description = "经度（WGS84）")
    private BigDecimal longitude;

    /**
     * 纬度（WGS84）
     */
    @Schema(description = "纬度（WGS84）")
    private BigDecimal latitude;

    /**
     * 通用报警值
     */
    @Schema(description = "通用报警值")
    private Long alarmValue;

    /**
     * 1078报警值
     */
    @Schema(description = "1078报警值")
    @TableField("alarm140_value")
    private Long alarm140Value;

    /**
     * 扩展报警值
     */
    @Schema(description = "扩展报警值")
    @TableField("alarm_e40_value")
    private Long alarmE40Value;

    /**
     * 数据入库时间
     */
    @Schema(description = "数据入库时间")
    private LocalDateTime createTime;

    /**
     * 数据更新时间
     */
    @Schema(description = "数据更新时间")
    private LocalDateTime updateTime;
}