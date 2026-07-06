package com.dr.driver.service.service;

import com.dr.driver.common.common.dto.request.app.AppCarRentalPlaceOrderRequest;
import com.dr.driver.service.dto.RentalPaymentRequestDTO;
import com.dr.driver.service.dto.RentalPaymentResponseDTO;
import com.dr.driver.service.entity.Vehicle;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 车辆信息表 服务类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-14
 */
public interface VehicleService extends IService<Vehicle> {

    /**
     * 车辆信息
     * @return
     */
    List<Vehicle> appVehicleList();

    /**
     * 通过车行ID查询车辆列表
     * @param shopId 车行ID
     * @return 车辆列表
     */
    List<Vehicle> getVehiclesByShopId(Long shopId);

    /**
     * 分页查询车辆列表（带条件）
     * @param page 分页对象
     * @param params 查询条件
     * @return 分页结果
     */
    IPage<Vehicle> pageWithCondition(Page<Vehicle> page, Map<String, Object> params);


    /**
     * 租车下单
     * @return
     */
    Map<String, Object> appCarRentalPlaceOrder(AppCarRentalPlaceOrderRequest request);

    /**
     * 租车付款
     * @param requestDTO 付款请求DTO
     * @return 付款响应DTO
     */
    RentalPaymentResponseDTO rentalPay(RentalPaymentRequestDTO requestDTO);

    /**
     * 租车退款
     * @param orderNo 订单号
     * @param driverId 司机ID
     * @param amount 退款金额
     * @return 是否成功
     */
    boolean rentalRefund(String orderNo, Long driverId, java.math.BigDecimal amount);

    /**
     * 还车
     * @param orderNo 订单号
     * @param driverId 司机ID
     * @param vehicleId 车辆ID
     * @param returnShopId 还车车行ID
     * @return 是否成功
     */
    boolean returnVehicle(String orderNo, Long driverId, Long vehicleId, Long returnShopId);
}
