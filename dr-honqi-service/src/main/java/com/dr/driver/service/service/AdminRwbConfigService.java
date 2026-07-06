package com.dr.driver.service.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dr.driver.service.entity.DriverRwbCalcRuleConfig;

import java.util.List;

/**
 * 后台管理 - RWB计算规则配置服务
 */
public interface AdminRwbConfigService {

    /**
     * 获取RWB计算规则配置列表
     *
     * @return 配置列表
     */
    List<DriverRwbCalcRuleConfig> list();

    /**
     * 分页获取RWB计算规则配置列表
     *
     * @param page 分页对象
     * @return 分页结果
     */
    IPage<DriverRwbCalcRuleConfig> page(Page<DriverRwbCalcRuleConfig> page);

    /**
     * 根据ID获取RWB计算规则配置
     *
     * @param id 配置ID
     * @return 配置信息
     */
    DriverRwbCalcRuleConfig getById(Integer id);

    /**
     * 新增RWB计算规则配置
     *
     * @param config 配置信息
     * @return 是否成功
     */
    boolean save(DriverRwbCalcRuleConfig config);

    /**
     * 更新RWB计算规则配置
     *
     * @param config 配置信息
     * @return 是否成功
     */
    boolean updateById(DriverRwbCalcRuleConfig config);

    /**
     * 删除RWB计算规则配置
     *
     * @param id 配置ID
     * @return 是否成功
     */
    boolean removeById(Integer id);

}
