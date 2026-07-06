package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.TableId;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 车主信息表
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-13
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "车主信息表")
public class VehicleOwner implements Serializable {

    private static final long serialVersionUID=1L;

    @Schema(description = "车主ID")
    @TableId(value = "owner_id", type = IdType.AUTO)
    private Long ownerId;

    @Schema(description = "车主中文名")
    private String zhName;

    @Schema(description = "车主英文名")
    private String engName;

    @Schema(description = "WhatsApp号码")
    private String wapp;

    @Schema(description = "联系电话")
    private String phone;

    @Schema(description = "车辆ID")
    private String vid;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;

    @Schema(description = "状态：0=禁用，1=启用")
    private Integer status = 1;


}
