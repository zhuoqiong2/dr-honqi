package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.service.entity.ChargingHubQuota;

import java.util.List;

/**
 * ChargingHub配额服务类
 */
public interface ChargingHubQuotaService extends IService<ChargingHubQuota> {

    /**
     * 根据unit和日期查询配额列表
     * @param unit 配额类型
     * @param quotaDate 日期
     * @return 配额列表
     */
    List<ChargingHubQuota> getByUnitAndDate(String unit, String quotaDate);

    /**
     * 保存或更新配额
     * @param quota 配额对象
     * @return 是否成功
     */
    boolean saveOrUpdateQuota(ChargingHubQuota quota);
}