package com.dr.driver.service.service;

import com.dr.driver.service.entity.VehicleShop;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.Map;

/**
 * <p>
 * 车行信息表 服务类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
public interface VehicleShopService extends IService<VehicleShop> {

    /**
     * 分页查询车行列表（带条件）
     * @param page 分页对象
     * @param params 查询条件
     * @return 分页结果
     */
    IPage<VehicleShop> pageWithCondition(Page<VehicleShop> page, Map<String, Object> params);

}

