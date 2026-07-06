package com.dr.driver.service.service.impl;

import com.dr.driver.service.entity.VehicleHealth;
import com.dr.driver.service.mapper.VehicleHealthMapper;
import com.dr.driver.service.service.VehicleHealthService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 车辆健康检查表 服务实现类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleHealthServiceImpl extends ServiceImpl<VehicleHealthMapper, VehicleHealth> implements VehicleHealthService {

}
