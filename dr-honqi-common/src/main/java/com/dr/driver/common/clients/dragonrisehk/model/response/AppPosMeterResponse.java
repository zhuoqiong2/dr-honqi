package com.dr.driver.common.clients.dragonrisehk.model.response;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 车载计价器响应
 */
@Data
public class AppPosMeterResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 返回记录总条数
     */
    private Integer count;

    /**
     * 交易/行程记录列表
     */
    private List<PosMeterItem> items;

    /**
     * 计价器记录项
     */
    @Data
    public static class PosMeterItem implements Serializable {
        private static final long serialVersionUID = 1L;

        /**
         * 记录唯一标识
         */
        private Integer id;

        /**
         * 车牌号
         */
        private String vid;

        /**
         * 车队/公司名称
         */
        private String CompanyName;

        /**
         * 行程开始时间
         */
        private String Begintime;

        /**
         * 行程结束时间
         */
        private String Endtime;

        /**
         * 时间戳
         */
        private String time_s;

        /**
         * 出发地纬度
         */
        private String BeginLatitude;

        /**
         * 出发地经度
         */
        private String BeginLongitude;

        /**
         * 目的地纬度
         */
        private String EndLatitude;

        /**
         * 目的地经度
         */
        private String EndLongitude;

        /**
         * 计费里程（单位：千米）
         */
        private String MileMeter;

        /**
         * 空驶里程（单位：千米）
         */
        private String Emptymilemeter;

        /**
         * 总行驶里程（单位：千米）
         */
        private String TotalMileage;

        /**
         * 基础车费
         */
        private String Money;

        /**
         * 附加费用
         */
        private Integer AdditionMoney;

        /**
         * 应付总金额
         */
        private Integer total;

        /**
         * 等待时间
         */
        private String Waittime;
    }
}