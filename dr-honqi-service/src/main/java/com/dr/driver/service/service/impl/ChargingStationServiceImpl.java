package com.dr.driver.service.service.impl;

import com.dr.driver.service.entity.ChargingStation;
import com.dr.driver.service.mapper.ChargingStationMapper;
import com.dr.driver.service.service.ChargingStationService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 充电站信息表 服务实现类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-22
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChargingStationServiceImpl extends ServiceImpl<ChargingStationMapper, ChargingStation> implements ChargingStationService {

}
