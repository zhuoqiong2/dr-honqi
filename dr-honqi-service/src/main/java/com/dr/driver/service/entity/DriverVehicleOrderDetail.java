package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 出租车营运明细数据表
 */
@Data
@TableName("driver_vehicle_order_detail")
@Schema(name = "DriverVehicleOrderDetail", description = "出租车营运明细数据表")
public class DriverVehicleOrderDetail {

    /**
     * 自增主键ID
     */
    @TableId(type = IdType.AUTO)
    @Schema(description = "自增主键ID")
    private Long id;

    /**
     * 订单编号
     */
    @Schema(description = "订单编号")
    private String orderNo;

    /**
     * 所属单位（对应接口TenantNo）
     */
    @Schema(description = "所属单位（对应接口TenantNo）")
    private String tenantNo;

    /**
     * 车辆所属公司或车队名称（对应接口CompanyName，可空）
     */
    @Schema(description = "车辆所属公司或车队名称（对应接口CompanyName，可空）")
    private String companyName;

    /**
     * 车牌号码（对应接口VehNum）
     */
    @Schema(description = "车牌号码（对应接口VehNum）")
    private String vehNum;

    /**
     * 司机名称（对应接口DriverName，可空）
     */
    @Schema(description = "司机名称（对应接口DriverName，可空）")
    private String driverName;

    /**
     * 营运开始时间（对应接口Begintime）
     */
    @Schema(description = "营运开始时间（对应接口Begintime）")
    private LocalDateTime beginTime;

    /**
     * 营运结束时间（对应接口Endtime）
     */
    @Schema(description = "营运结束时间（对应接口Endtime）")
    private LocalDateTime endTime;

    /**
     * 营运里程（对应接口MileMeter，保留2位小数）
     */
    @Schema(description = "营运里程（对应接口MileMeter，保留2位小数）")
    private BigDecimal mileMeter;

    /**
     * 空车里程（对应接口Emptymilemeter，保留2位小数）
     */
    @Schema(description = "空车里程（对应接口Emptymilemeter，保留2位小数）")
    private BigDecimal emptyMilemeter;

    /**
     * 行驶里程（对应接口TotalMileage，保留2位小数）
     */
    @Schema(description = "行驶里程（对应接口TotalMileage，保留2位小数）")
    private BigDecimal totalMileage;

    /**
     * 等候时间（对应接口Waittime，单位：秒/分钟，按接口返回值定义）
     */
    @Schema(description = "等候时间（对应接口Waittime，单位：秒/分钟，按接口返回值定义）")
    private Integer waitTime;

    /**
     * 营运金额（对应接口Money，保留2位小数，金额单位：元）
     */
    @Schema(description = "营运金额（对应接口Money，保留2位小数，金额单位：元）")
    private BigDecimal money;

    /**
     * 交易卡号（对应接口Cardid，可空）
     */
    @Schema(description = "交易卡号（对应接口Cardid，可空）")
    private String cardId;

    /**
     * 交易卡原金额（对应接口Originalmoney，保留4位小数）
     */
    @Schema(description = "交易卡原金额（对应接口Originalmoney，保留4位小数）")
    private BigDecimal originalMoney;

    /**
     * 交易卡余额（对应接口OverSummoney，保留4位小数）
     */
    @Schema(description = "交易卡余额（对应接口OverSummoney，保留4位小数）")
    private BigDecimal overSumMoney;

    /**
     * 乘客评价（对应接口Evaluation，可空）
     */
    @Schema(description = "乘客评价（对应接口Evaluation，可空）")
    private String evaluation;

    /**
     * 附加费（对应接口AdditionMoney，保留4位小数）
     */
    @Schema(description = "附加费（对应接口AdditionMoney，保留4位小数）")
    private BigDecimal additionMoney;

    /**
     * 起始地址（对应接口BeginAddress，可空）
     */
    @Schema(description = "起始地址（对应接口BeginAddress，可空）")
    private String beginAddress;

    /**
     * 结束地址（对应接口EndAddress，可空）
     */
    @Schema(description = "结束地址（对应接口EndAddress，可空）")
    private String endAddress;

    /**
     * 起始地址纬度（WGS84，对应接口BeginLatitude，保留6位小数）
     */
    @Schema(description = "起始地址纬度（WGS84，对应接口BeginLatitude，保留6位小数）")
    private BigDecimal beginLatitude;

    /**
     * 起始地址经度（WGS84，对应接口BeginLongitude，保留6位小数）
     */
    @Schema(description = "起始地址经度（WGS84，对应接口BeginLongitude，保留6位小数）")
    private BigDecimal beginLongitude;

    /**
     * 结束地址纬度（WGS84，对应接口EndLatitude，保留6位小数）
     */
    @Schema(description = "结束地址纬度（WGS84，对应接口EndLatitude，保留6位小数）")
    private BigDecimal endLatitude;

    /**
     * 结束地址经度（WGS84，对应接口EndLongitude，保留6位小数）
     */
    @Schema(description = "结束地址经度（WGS84，对应接口EndLongitude，保留6位小数）")
    private BigDecimal endLongitude;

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
