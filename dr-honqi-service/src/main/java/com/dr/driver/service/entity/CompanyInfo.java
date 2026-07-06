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
 * 车队公司信息表
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-13
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "车队公司信息表")
public class CompanyInfo implements Serializable {

    private static final long serialVersionUID=1L;

    @Schema(description = "车队公司ID")
    @TableId(value = "com_id", type = IdType.AUTO)
    private String comId;

    @Schema(description = "申请人ID")
    private String appId;

    @Schema(description = "公司英文名")
    private String comNameEng;

    @Schema(description = "公司中文名")
    private String comNameZh;

    @Schema(description = "公司地址")
    private String comAddress;

    @Schema(description = "公司电话")
    private Long comPhone;

    @Schema(description = "公司邮箱")
    private String email;

    @Schema(description = "邮寄地址")
    private String mailAdd;

    @Schema(description = "商业登记号或香港身份证号")
    private String br;

    @Schema(description = "系统合同号")
    private String sysId;

    @Schema(description = "申请人中文名")
    private String applicantZh;

    @Schema(description = "申请人英文名")
    private String applicantEng;

    @Schema(description = "申请人电话")
    private String applicantPhone;

    @Schema(description = "申请人邮箱")
    private String applicantEmail;

    @Schema(description = "出租车服务角色")
    private String role;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;


}
