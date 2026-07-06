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
 * 充电站信息表
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "充电站信息表")
public class ChargingStation implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "充电站ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "充电站名称")
    private String stationName;

    @Schema(description = "地址")
    private String stationAddress;

    @Schema(description = "运营商")
    private String operator;

    @Schema(description = "联系电话")
    private String contactPhone;

    @Schema(description = "纬度")
    private BigDecimal latitude;

    @Schema(description = "经度")
    private BigDecimal longitude;

    @Schema(description = "状态：0=停用，1=正常")
    private Integer status;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;


}
