package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.service.entity.DriverFreeKwhCoupon;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 司机免费换电优惠券表 服务类
 */
public interface DriverFreeKwhCouponService extends IService<DriverFreeKwhCoupon> {

    /**
     * 根据司机ID查询优惠券列表
     * @param driverId 司机ID
     * @return 优惠券列表
     */
    List<DriverFreeKwhCoupon> getCouponsByDriverId(Long driverId);

    /**
     * 根据司机ID和类型查询优惠券列表
     * @param driverId 司机ID
     * @param type 类型: 0-未使用, 1-已使用, 2-已过期
     * @return 优惠券列表
     */
    List<DriverFreeKwhCoupon> getCouponsByDriverIdAndType(Long driverId, Integer type);

    /**
     * 批量创建优惠券
     * @param coupons 优惠券列表
     * @return 是否创建成功
     */
    boolean batchCreateCoupons(List<DriverFreeKwhCoupon> coupons);

    /**
     * 更新优惠券状态
     * @param id 优惠券ID
     * @param status 状态: 0-未使用, 1-已使用, 2-已过期
     * @return 是否更新成功
     */
    boolean updateCouponStatus(Long id, Integer status);

    /**
     * RWB兑换电量
     * @param driverId 司机ID
     * @return 兑换结果，包含兑换的电量度数等信息
     */
    Map<String, Object> exchangeRwb(Long driverId);

    /**
     * 获取今日可用换电优惠券数量
     * @param driverId 司机ID
     * @return 今日可用优惠券数量
     */
    Integer getTodayAvailableCouponCount(Long driverId);

    /**
     * 获取本月已使用优惠券数量
     * @param driverId 司机ID
     * @return 本月已使用优惠券数量
     */
    Integer getMonthlyUsedCouponCount(Long driverId);

    /**
     * 获取本月累计优惠券数量
     * @param driverId 司机ID
     * @return 本月累计优惠券数量
     */
    Integer getMonthlyTotalCouponCount(Long driverId);

    /**
     * 获取已过期优惠券数量
     * @param driverId 司机ID
     * @return 已过期优惠券数量（status=0且已过期的）
     */
    Integer getExpiredCouponCount(Long driverId);

    /**
     * 使用优惠券换电
     * @param driverId 司机ID
     * @param couponId 优惠券ID
     * @return 使用结果
     */
    Map<String, Object> useCouponForKwh(Long driverId, Long couponId);

}
