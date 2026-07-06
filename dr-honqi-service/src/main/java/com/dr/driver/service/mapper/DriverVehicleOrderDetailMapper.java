package com.dr.driver.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dr.driver.service.entity.DriverVehicleOrderDetail;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 出租车营运明细数据表 Mapper
 */
public interface DriverVehicleOrderDetailMapper extends BaseMapper<DriverVehicleOrderDetail> {

    List<DriverVehicleOrderDetail> appGetByOrderNoOrderDetailList(@Param("orderNo")String orderNo);

}
