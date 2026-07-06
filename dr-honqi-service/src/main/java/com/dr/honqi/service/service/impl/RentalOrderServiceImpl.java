package com.dr.honqi.service.service.impl;

import com.dr.honqi.service.entity.DriverVehicleOrder;
import com.dr.honqi.service.mapper.RentalOrderMapper;
import com.dr.honqi.service.service.RentalOrderService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 租车订单表 服务实现类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RentalOrderServiceImpl extends ServiceImpl<RentalOrderMapper, DriverVehicleOrder> implements RentalOrderService {

}
