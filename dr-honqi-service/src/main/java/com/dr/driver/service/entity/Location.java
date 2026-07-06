package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 地点信息表
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "地点信息表")
public class Location implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "地点名称")
    private String name;

    @Schema(description = "详细地址")
    private String address;

    @Schema(description = "经度 (-180.0000000 到 180.0000000)")
    private BigDecimal longitude;

    @Schema(description = "纬度 (-90.0000000 到 90.0000000)")
    private BigDecimal latitude;

    @Schema(description = "类型：0-充电桩，1-维修站，2-回收站")
    private Integer type;

    @Schema(description = "规则启用状态：1-启用 0-停用")
    private Integer isActive;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}