package com.dr.driver.service.service.impl;

import com.dr.driver.service.entity.VehicleShop;
import com.dr.driver.service.mapper.VehicleShopMapper;
import com.dr.driver.service.service.VehicleShopService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.Map;

/**
 * <p>
 * 车行信息表 服务实现类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleShopServiceImpl extends ServiceImpl<VehicleShopMapper, VehicleShop> implements VehicleShopService {

    @Override
    public IPage<VehicleShop> pageWithCondition(Page<VehicleShop> page, Map<String, Object> params) {
        // 构建查询条件
        LambdaQueryWrapper<VehicleShop> queryWrapper = new LambdaQueryWrapper<>();
        
        // 车行名称模糊查询
        if (params.containsKey("shopName") && params.get("shopName") != null && !params.get("shopName").toString().isEmpty()) {
            queryWrapper.like(VehicleShop::getShopName, params.get("shopName"));
        }
        
        // 车行状态精确查询
        if (params.containsKey("status") && params.get("status") != null) {
            queryWrapper.eq(VehicleShop::getStatus, params.get("status"));
        }
        
        // 联系人模糊查询
        if (params.containsKey("contactPerson") && params.get("contactPerson") != null && !params.get("contactPerson").toString().isEmpty()) {
            queryWrapper.like(VehicleShop::getContactPerson, params.get("contactPerson"));
        }
        
        // 联系电话模糊查询
        if (params.containsKey("contactPhone") && params.get("contactPhone") != null && !params.get("contactPhone").toString().isEmpty()) {
            queryWrapper.like(VehicleShop::getContactPhone, params.get("contactPhone"));
        }
        
        return this.page(page, queryWrapper);
    }

}

