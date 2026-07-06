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
 * 司机-车辆绑定关系表
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-13
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "司机-车辆绑定关系表")
public class DriverVehiclePair implements Serializable {

    private static final long serialVersionUID=1L;

    @Schema(description = "绑定记录ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "司机认证ID（关联司机表）")
    private String authId;

    @Schema(description = "车辆ID（关联车辆表）")
    private String vid;

    @Schema(description = "绑定时间")
    private LocalDateTime pairTime;

    @Schema(description = "解绑时间（null 表示未解绑）")
    private LocalDateTime unpairTime;

    @Schema(description = "绑定状态（1:已绑定/0:已解绑）")
    private Integer status;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;


}
