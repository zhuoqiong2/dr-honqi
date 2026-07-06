package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 免租兑换配置表
 */
@Data
@TableName("driver_free_day_config")
@Schema(description = "免租兑换配置表")
public class DriverFreeDayConfig {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "商品等级：1-6")
    private Integer dayLevel;

    @Schema(description = "消耗RWB数量")
    private BigDecimal rwbAmount;

    @Schema(description = "免租天数")
    private Integer freeDays;

    @Schema(description = "标题")
    @Length(max = 50)
    private String title;

    @Schema(description = "状态：0=禁用，1=启用")
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}