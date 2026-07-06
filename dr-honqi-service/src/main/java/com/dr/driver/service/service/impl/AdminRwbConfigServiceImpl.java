package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dr.driver.service.entity.DriverRwbCalcRuleConfig;
import com.dr.driver.service.service.AdminRwbConfigService;
import com.dr.driver.service.service.DriverRwbCalcRuleConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 后台管理 - RWB计算规则配置服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminRwbConfigServiceImpl implements AdminRwbConfigService {

    private final DriverRwbCalcRuleConfigService driverRwbCalcRuleConfigService;

    @Override
    public List<DriverRwbCalcRuleConfig> list() {
        try {
            return driverRwbCalcRuleConfigService.list();
        } catch (Exception e) {
            log.error("获取RWB计算规则配置列表失败", e);
            throw e;
        }
    }

    @Override
    public IPage<DriverRwbCalcRuleConfig> page(Page<DriverRwbCalcRuleConfig> page) {
        try {
            return driverRwbCalcRuleConfigService.page(page);
        } catch (Exception e) {
            log.error("分页获取RWB计算规则配置列表失败", e);
            throw e;
        }
    }

    @Override
    public DriverRwbCalcRuleConfig getById(Integer id) {
        try {
            return driverRwbCalcRuleConfigService.getById(id);
        } catch (Exception e) {
            log.error("根据ID获取RWB计算规则配置失败", e);
            throw e;
        }
    }

    @Override
    public boolean save(DriverRwbCalcRuleConfig config) {
        try {
            return driverRwbCalcRuleConfigService.save(config);
        } catch (Exception e) {
            log.error("新增RWB计算规则配置失败", e);
            throw e;
        }
    }

    @Override
    public boolean updateById(DriverRwbCalcRuleConfig config) {
        try {
            return driverRwbCalcRuleConfigService.updateById(config);
        } catch (Exception e) {
            log.error("更新RWB计算规则配置失败", e);
            throw e;
        }
    }

    @Override
    public boolean removeById(Integer id) {
        try {
            return driverRwbCalcRuleConfigService.removeById(id);
        } catch (Exception e) {
            log.error("删除RWB计算规则配置失败", e);
            throw e;
        }
    }

}