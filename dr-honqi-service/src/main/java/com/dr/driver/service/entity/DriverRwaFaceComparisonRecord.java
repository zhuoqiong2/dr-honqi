package com.dr.driver.service.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.util.Date;

/**
 * RWA人脸比较记录表实体类
 */
@Data
@TableName("driver_rwa_face_comparison_record")
public class DriverRwaFaceComparisonRecord {

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 车牌号
     */
    private String vid;

    /**
     * 抓拍摄像时间
     */
    private Date captureTime;

    /**
     * 匹配状态：0-未匹配，1-匹配成功，2-匹配失败
     */
    private Integer matchStatus;

    /**
     * 匹配到的用户ID
     */
    private Long driverId;

    /**
     * 相似度得分
     */
    private Double similarityScore;

    /**
     * 错误信息
     */
    private String errorMessage;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     * 匹配状态文本
     */
    @TableField(exist = false)
    private String matchStatusText;

    /**
     * 司机信息
     */
    @TableField(exist = false)
    private DriverUser driverUser;

    /**
     * 获取匹配状态文本
     */
    public String getMatchStatusText() {
        switch (matchStatus) {
            case 0:
                return "未匹配";
            case 1:
                return "匹配成功";
            case 2:
                return "匹配失败";
            default:
                return "未知";
        }
    }
}