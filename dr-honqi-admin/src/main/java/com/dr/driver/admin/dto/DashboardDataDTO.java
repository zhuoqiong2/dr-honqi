package com.dr.driver.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 数据看板DTO
 */
@Data
@Schema(description = "数据看板")
public class DashboardDataDTO implements Serializable {

    /**
     * RWB数据
     */
    @Schema(description = "RWB数据")
    private RwbData rwbData;

    /**
     * 司机数据
     */
    @Schema(description = "司机数据")
    private DriverData driverData;

    /**
     * 订单数据
     */
    @Schema(description = "订单数据")
    private OrderData orderData;

    /**
     * 充电换电数据
     */
    @Schema(description = "充电换电数据")
    private ChargingData chargingData;

    /**
     * RWB数据
     */
    @Data
    public static class RwbData implements Serializable {
        @Schema(description = "RWB产出-今日")
        private BigDecimal rwbOutputToday;
        @Schema(description = "RWB产出-昨日")
        private BigDecimal rwbOutputYesterday;
        @Schema(description = "RWB产出-前天")
        private BigDecimal rwbOutputDayBeforeYesterday;
        @Schema(description = "RWB产出-本月")
        private BigDecimal rwbOutputThisMonth;
        @Schema(description = "RWB产出-上月")
        private BigDecimal rwbOutputLastMonth;
        @Schema(description = "RWB产出-总计")
        private BigDecimal rwbOutputTotal;

        @Schema(description = "里程挖矿-今日")
        private Integer mileageMiningToday;
        @Schema(description = "里程挖矿-昨日")
        private Integer mileageMiningYesterday;
        @Schema(description = "里程挖矿-前天")
        private Integer mileageMiningDayBeforeYesterday;
        @Schema(description = "里程挖矿-本月")
        private Integer mileageMiningThisMonth;
        @Schema(description = "里程挖矿-上月")
        private Integer mileageMiningLastMonth;
        @Schema(description = "里程挖矿-总计")
        private Integer mileageMiningTotal;

        @Schema(description = "POS挖矿-今日")
        private Integer posMiningToday;
        @Schema(description = "POS挖矿-昨日")
        private Integer posMiningYesterday;
        @Schema(description = "POS挖矿-前天")
        private Integer posMiningDayBeforeYesterday;
        @Schema(description = "POS挖矿-本月")
        private Integer posMiningThisMonth;
        @Schema(description = "POS挖矿-上月")
        private Integer posMiningLastMonth;
        @Schema(description = "POS挖矿-总计")
        private Integer posMiningTotal;

        @Schema(description = "换电奖励-今日")
        private Integer batterySwapRewardToday;
        @Schema(description = "换电奖励-昨日")
        private Integer batterySwapRewardYesterday;
        @Schema(description = "换电奖励-前天")
        private Integer batterySwapRewardDayBeforeYesterday;
        @Schema(description = "换电奖励-本月")
        private Integer batterySwapRewardThisMonth;
        @Schema(description = "换电奖励-上月")
        private Integer batterySwapRewardLastMonth;
        @Schema(description = "换电奖励-总计")
        private Integer batterySwapRewardTotal;

        @Schema(description = "成就奖励-今日")
        private Integer achievementRewardToday;
        @Schema(description = "成就奖励-昨日")
        private Integer achievementRewardYesterday;
        @Schema(description = "成就奖励-前天")
        private Integer achievementRewardDayBeforeYesterday;
        @Schema(description = "成就奖励-本月")
        private Integer achievementRewardThisMonth;
        @Schema(description = "成就奖励-上月")
        private Integer achievementRewardLastMonth;
        @Schema(description = "成就奖励-总计")
        private Integer achievementRewardTotal;
    }

    /**
     * 司机数据
     */
    @Data
    public static class DriverData implements Serializable {
        @Schema(description = "总司机数")
        private Long totalDrivers;
        @Schema(description = "活跃司机数-今日")
        private Long activeDriversToday;
        @Schema(description = "活跃司机数-昨日")
        private Long activeDriversYesterday;
        @Schema(description = "活跃司机数-前天")
        private Long activeDriversDayBeforeYesterday;
        @Schema(description = "活跃司机数-本月")
        private Long activeDriversThisMonth;
        @Schema(description = "新增司机-今日")
        private Long newDriversToday;
        @Schema(description = "新增司机-昨日")
        private Long newDriversYesterday;
        @Schema(description = "新增司机-前天")
        private Long newDriversDayBeforeYesterday;
        @Schema(description = "新增司机-本月")
        private Long newDriversThisMonth;
    }

    /**
     * 订单数据
     */
    @Data
    public static class OrderData implements Serializable {
        @Schema(description = "订单数-今日")
        private Long orderCountToday;
        @Schema(description = "订单数-昨日")
        private Long orderCountYesterday;
        @Schema(description = "订单数-前天")
        private Long orderCountDayBeforeYesterday;
        @Schema(description = "订单数-本月")
        private Long orderCountThisMonth;
        @Schema(description = "订单数-上月")
        private Long orderCountLastMonth;
        @Schema(description = "订单数-总计")
        private Long orderCountTotal;

        @Schema(description = "总里程-今日")
        private BigDecimal totalMileageToday;
        @Schema(description = "总里程-昨日")
        private BigDecimal totalMileageYesterday;
        @Schema(description = "总里程-前天")
        private BigDecimal totalMileageDayBeforeYesterday;
        @Schema(description = "总里程-本月")
        private BigDecimal totalMileageThisMonth;
        @Schema(description = "总里程-上月")
        private BigDecimal totalMileageLastMonth;
        @Schema(description = "总里程-总计")
        private BigDecimal totalMileageTotal;

        @Schema(description = "POS营收-今日")
        private BigDecimal posRevenueToday;
        @Schema(description = "POS营收-昨日")
        private BigDecimal posRevenueYesterday;
        @Schema(description = "POS营收-前天")
        private BigDecimal posRevenueDayBeforeYesterday;
        @Schema(description = "POS营收-本月")
        private BigDecimal posRevenueThisMonth;
        @Schema(description = "POS营收-上月")
        private BigDecimal posRevenueLastMonth;
        @Schema(description = "POS营收-总计")
        private BigDecimal posRevenueTotal;
    }

    /**
     * 充电换电数据
     */
    @Data
    public static class ChargingData implements Serializable {
        @Schema(description = "换电次数-今日")
        private Integer swapCountToday;
        @Schema(description = "换电次数-昨日")
        private Integer swapCountYesterday;
        @Schema(description = "换电次数-前天")
        private Integer swapCountDayBeforeYesterday;
        @Schema(description = "换电次数-本月")
        private Integer swapCountThisMonth;
        @Schema(description = "换电次数-上月")
        private Integer swapCountLastMonth;
        @Schema(description = "换电次数-总计")
        private Integer swapCountTotal;

        @Schema(description = "充电次数-今日")
        private Integer chargeCountToday;
        @Schema(description = "充电次数-昨日")
        private Integer chargeCountYesterday;
        @Schema(description = "充电次数-前天")
        private Integer chargeCountDayBeforeYesterday;
        @Schema(description = "充电次数-本月")
        private Integer chargeCountThisMonth;
        @Schema(description = "充电次数-上月")
        private Integer chargeCountLastMonth;
        @Schema(description = "充电次数-总计")
        private Integer chargeCountTotal;
    }
}
