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
 * 车辆健康检查表
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "车辆健康检查表")
public class VehicleHealth implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "检查ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "车辆ID")
    private Long vehicleId;

    @Schema(description = "检查车行ID")
    private Long shopId;

    @Schema(description = "检查时间")
    private LocalDateTime checkTime;

    @Schema(description = "检查时里程（公里）")
    private BigDecimal mileage;

    @Schema(description = "整体状态：0=需维修，1=正常")
    private Integer overallStatus;

    @Schema(description = "检查项目")
    private String checkItems;

    @Schema(description = "检查人")
    private String checker;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;


}
