package com.dr.honqi.service.service;

import com.dr.honqi.common.common.dto.request.app.AppCarRentalPlaceOrderRequest;
import com.dr.honqi.service.dto.RentalPaymentRequestDTO;
import com.dr.honqi.service.dto.RentalPaymentResponseDTO;
import com.dr.honqi.service.entity.VehicleHonqi;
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
public interface VehicleHonqiService extends IService<VehicleHonqi> {

    /**
     * 车辆信息
     * @return
     */
    List<VehicleHonqi> appVehicleHonqiList();

    /**
     * 通过车行ID查询车辆列表
     * @param shopId 车行ID
     * @return 车辆列表
     */
    List<VehicleHonqi> getVehicleHonqisByShopId(Long shopId);

    /**
     * 分页查询车辆列表（带条件）
     * @param page 分页对象
     * @param params 查询条件
     * @return 分页结果
     */
    IPage<VehicleHonqi> pageWithCondition(Page<VehicleHonqi> page, Map<String, Object> params);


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
    boolean returnVehicleHonqi(String orderNo, Long driverId, Long vehicleId, Long returnShopId);
}
