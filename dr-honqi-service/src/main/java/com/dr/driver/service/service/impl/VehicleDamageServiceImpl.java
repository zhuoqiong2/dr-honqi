package com.dr.driver.service.service.impl;

import com.dr.driver.service.entity.VehicleDamage;
import com.dr.driver.service.mapper.VehicleDamageMapper;
import com.dr.driver.service.service.VehicleDamageService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 车辆破损记录表 服务实现类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleDamageServiceImpl extends ServiceImpl<VehicleDamageMapper, VehicleDamage> implements VehicleDamageService {

}
