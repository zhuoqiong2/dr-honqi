package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * NFC打卡记录表
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "NFC打卡记录表")
@TableName("driver_nfc_record")
public class DriverNfcRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "哈希值")
    private String hash;

    @Schema(description = "VID")
    private String vid;

    @Schema(description = "NFC编号")
    private String nfcNo;

    @Schema(description = "是否有效 0-无效 1-有效")
    private Integer valid;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @TableField(exist = false)
    private LocalDateTime createdAt;

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "打卡类型 0-上班 1-下班")
    private Integer clockType;

    @Schema(description = "动作类型 0-扫描上下班 1-强制下班")
    private Integer actionType;
}