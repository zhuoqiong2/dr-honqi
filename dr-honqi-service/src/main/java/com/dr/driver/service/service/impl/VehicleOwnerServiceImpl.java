package com.dr.driver.service.service.impl;

import com.dr.driver.service.entity.VehicleOwner;
import com.dr.driver.service.mapper.VehicleOwnerMapper;
import com.dr.driver.service.service.VehicleOwnerService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 车主信息表 服务实现类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-13
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleOwnerServiceImpl extends ServiceImpl<VehicleOwnerMapper, VehicleOwner> implements VehicleOwnerService {

}
