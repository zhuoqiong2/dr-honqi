package com.dr.driver.service.service.impl;

import com.dr.driver.service.entity.VehicleRealtime;
import com.dr.driver.service.mapper.VehicleRealtimeMapper;
import com.dr.driver.service.service.VehicleRealtimeService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 车辆实时数据表（可按需求分区或定期归档） 服务实现类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-13
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleRealtimeServiceImpl extends ServiceImpl<VehicleRealtimeMapper, VehicleRealtime> implements VehicleRealtimeService {

}
