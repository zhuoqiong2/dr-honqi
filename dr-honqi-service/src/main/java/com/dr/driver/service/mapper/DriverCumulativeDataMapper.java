package com.dr.driver.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dr.driver.service.entity.DriverCumulativeData;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;

/**
 * 司机累计数据 Mapper
 */
public interface DriverCumulativeDataMapper extends BaseMapper<DriverCumulativeData> {

    /**
     * 原子插入或更新累计数据（使用INSERT ON DUPLICATE KEY UPDATE）
     */
    int atomicSaveOrUpdate(@Param("data") AtomicSaveData data);

    /**
     * 原子保存数据对象
     */
    class AtomicSaveData {
        private Long driverId;
        private BigDecimal dayMileage;
        private BigDecimal dayPosAmount;
        private Integer daySwapCount;
        private Integer dayChargeCount;
        private Boolean hasWorkDay;

        public Long getDriverId() { return driverId; }
        public void setDriverId(Long driverId) { this.driverId = driverId; }
        public BigDecimal getDayMileage() { return dayMileage; }
        public void setDayMileage(BigDecimal dayMileage) { this.dayMileage = dayMileage; }
        public BigDecimal getDayPosAmount() { return dayPosAmount; }
        public void setDayPosAmount(BigDecimal dayPosAmount) { this.dayPosAmount = dayPosAmount; }
        public Integer getDaySwapCount() { return daySwapCount; }
        public void setDaySwapCount(Integer daySwapCount) { this.daySwapCount = daySwapCount; }
        public Integer getDayChargeCount() { return dayChargeCount; }
        public void setDayChargeCount(Integer dayChargeCount) { this.dayChargeCount = dayChargeCount; }
        public Boolean getHasWorkDay() { return hasWorkDay; }
        public void setHasWorkDay(Boolean hasWorkDay) { this.hasWorkDay = hasWorkDay; }
    }

}