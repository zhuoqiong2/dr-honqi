package com.dr.driver.service.mapper;

import com.dr.driver.service.entity.DriverFreeKwhCoupon;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * 司机免费换电优惠券表 Mapper 接口
 */
public interface DriverFreeKwhCouponMapper extends BaseMapper<DriverFreeKwhCoupon> {

    DriverFreeKwhCoupon selectByIdAndCouponId(Long id, String couponId);

    DriverFreeKwhCoupon selectByCouponId(String couponId);

}
