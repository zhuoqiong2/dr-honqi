package com.dr.driver.service.entity;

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
 * 车辆信息表
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-14
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "车辆信息表")
public class Vehicle implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "车辆ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "所属车主ID")
    private Long ownerId;

    @Schema(description = "托管车行ID")
    private Long shopId;

    @Schema(description = "车牌号")
    private String licensePlate;

    @Schema(description = "状态：0=可租，1=待审核，2=已出租，3=维修中")
    private Integer vehicleStatus;

    @Schema(description = "同步状态：0=定时任务同步，1=手动添加")
    private Integer syncStatus;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;

    // BJB API 返回的字段
    @Schema(description = "设备编号")
    private String deviceId;

    @Schema(description = "所属单位编号")
    private String comId;

    @Schema(description = "服务承诺期结束日期")
    private String serviceEnd;

    // 车主信息
    @Schema(description = "车主中文姓名")
    private String ownerZhNm;

    @Schema(description = "车主英文姓名")
    private String ownerEnNm;

    @Schema(description = "车主联系电话")
    private String ownerPhone;

}
