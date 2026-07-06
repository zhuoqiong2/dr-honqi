package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.util.Date;

/**
 * 司机支付通道配置表
 * 最终极致简洁版，无费率配置
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("driver_pay_channel")
public class DriverPayChannel implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 支付通道编码（唯一），与项目配置文件一一对应，如WX_PAY/ALI_PAY/UNION_PAY
     */
    @TableField("channel_code")
    private String channelCode;

    /**
     * 支付通道名称，如微信支付/支付宝/银联支付
     */
    @TableField("channel_name")
    private String channelName;

    /**
     * 支付类型 1-微信支付 2-支付宝 3-银联 4-聚合支付 5-线下转账 6-其他
     */
    @TableField("channel_type")
    private Integer channelType;


    /**
     * 状态 0-禁用 1-启用
     */
    @TableField("channel_status")
    private Integer status;

    /**
     * 排序值，数字越小越靠前
     */
    @TableField("sort")
    private Integer sort;

    /**
     * 备注，如通道所属服务商/合作期限等
     */
    @TableField("remark")
    private String remark;

    /**
     * 创建人
     */
    @TableField("creator")
    private String creator;

    /**
     * 创建时间
     */
    @TableField("create_time")
    private Date createTime;

    /**
     * 更新时间
     */
    @TableField("update_time")
    private Date updateTime;

}
