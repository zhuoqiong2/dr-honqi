package com.dr.driver.service.service.impl;

import com.dr.driver.service.entity.DriverVehiclePair;
import com.dr.driver.service.mapper.DriverVehiclePairMapper;
import com.dr.driver.service.service.DriverVehiclePairService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 司机-车辆绑定关系表 服务实现类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-13
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverVehiclePairServiceImpl extends ServiceImpl<DriverVehiclePairMapper, DriverVehiclePair> implements DriverVehiclePairService {

}
