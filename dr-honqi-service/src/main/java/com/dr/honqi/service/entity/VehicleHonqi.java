package com.dr.honqi.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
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
@TableName("vehicle_honqi")
@Schema(description = "车辆信息表")
public class VehicleHonqi implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "车辆ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "车牌号")
    private String licensePlate;

    @Schema(description = "车型分类")
    private String vehicleCategory;

    @Schema(description = "状态：0=可租，1=待审核，2=已出租，3=维修中")
    private Integer vehicleStatus;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;

    @Schema(description = "同步状态：0=定时任务同步，1=手动添加")
    private Integer syncStatus;

    @Schema(description = "设备id")
    private Long deviceId;

    @Schema(description = "com_id")
    private String comId;

    @Schema(description = "车主中文姓名")
    private String ownerZhNm;

    @Schema(description = "车主英文姓名")
    private String ownerEnNm;

}
