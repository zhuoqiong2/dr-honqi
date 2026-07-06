package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.service.entity.ChargingHubQuota;
import com.dr.driver.service.mapper.ChargingHubQuotaMapper;
import com.dr.driver.service.service.ChargingHubQuotaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * ChargingHub配额服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChargingHubQuotaServiceImpl extends ServiceImpl<ChargingHubQuotaMapper, ChargingHubQuota>
        implements ChargingHubQuotaService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public List<ChargingHubQuota> getByUnitAndDate(String unit, String quotaDate) {
        try {
            LocalDate date = LocalDate.parse(quotaDate, DATE_FORMATTER);
            return this.lambdaQuery()
                    .eq(ChargingHubQuota::getUnit, unit)
                    .eq(ChargingHubQuota::getQuotaDate, date)
                    .list();
        } catch (Exception e) {
            log.error("查询配额失败, unit: {}, quotaDate: {}, 错误: {}", unit, quotaDate, e.getMessage());
            return null;
        }
    }

    @Override
    public boolean saveOrUpdateQuota(ChargingHubQuota quota) {
        try {
            // 根据unit、quotaValue和quotaDate判断是否存在
            LambdaQueryWrapper<ChargingHubQuota> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(ChargingHubQuota::getUnit, quota.getUnit())
                    .eq(ChargingHubQuota::getQuotaValue, quota.getQuotaValue())
                    .eq(ChargingHubQuota::getQuotaDate, quota.getQuotaDate());

            ChargingHubQuota existing = this.getOne(wrapper);
            if (existing != null) {
                // 更新
                quota.setId(existing.getId());
                return this.updateById(quota);
            } else {
                // 新增
                return this.save(quota);
            }
        } catch (Exception e) {
            log.error("保存配额失败, quota: {}, 错误: {}", quota, e.getMessage());
            return false;
        }
    }
}