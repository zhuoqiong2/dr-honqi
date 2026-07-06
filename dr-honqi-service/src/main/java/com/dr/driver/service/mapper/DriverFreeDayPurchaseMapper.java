package com.dr.driver.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dr.driver.service.entity.DriverFreeDayPurchase;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 用户免租购买记录Mapper
 */
@Mapper
public interface DriverFreeDayPurchaseMapper extends BaseMapper<DriverFreeDayPurchase> {

    /**
     * 查询用户可用免租天数
     */
    Integer countAvailableByDriverId(Long driverId);

    /**
     * 查询用户当月购买记录
     */
    List<DriverFreeDayPurchase> selectByDriverIdAndMonth(Long driverId, String purchaseMonth);

    /**
     * 检查用户当月是否已购买该等级
     */
    DriverFreeDayPurchase selectByDriverIdAndMonthAndLevel(Long driverId, String purchaseMonth, Integer dayLevel);
}