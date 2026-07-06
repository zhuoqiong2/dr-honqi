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
 * Integer信息表
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "车行信息表")
public class VehicleShop implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "车行ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "车行名称")
    private String shopName;

    @Schema(description = "车行地址")
    private String shopAddress;

    @Schema(description = "联系人")
    private String contactPerson;

    @Schema(description = "联系电话")
    private String contactPhone;

    @Schema(description = "营业执照编号")
    private String businessLicenseNo;

    @Schema(description = "指定单位(如:HKSD)")
    private String tenantNo;

    @Schema(description = "状态：0=停业，1=营业")
    private Integer status;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;


}
