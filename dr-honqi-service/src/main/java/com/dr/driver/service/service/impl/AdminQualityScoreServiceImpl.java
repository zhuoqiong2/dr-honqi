package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.service.dto.QualityScoreBatchDTO;
import com.dr.driver.service.entity.DriverQualityScoreConfig;
import com.dr.driver.service.mapper.DriverQualityScoreConfigMapper;
import com.dr.driver.service.service.AdminQualityScoreService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 后台管理质素评分服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminQualityScoreServiceImpl extends ServiceImpl<DriverQualityScoreConfigMapper, DriverQualityScoreConfig> implements AdminQualityScoreService {

    private final DriverQualityScoreConfigMapper driverQualityScoreConfigMapper;

    @Override
    public List<DriverQualityScoreConfig> adminListTree() {
        try {
            return driverQualityScoreConfigMapper.selectList(null);
        } catch (Exception e) {
            log.error("获取质素评分配置树形结构失败", e);
            return new ArrayList<>();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean adminBatchAdd(QualityScoreBatchDTO batchDTO) {
        try {
            List<DriverQualityScoreConfig> dimensions = batchDTO.getDimensions();
            if (dimensions == null || dimensions.isEmpty()) {
                return false;
            }

            for (DriverQualityScoreConfig dimensionConfig : dimensions) {
                driverQualityScoreConfigMapper.insert(dimensionConfig);
            }
            return true;
        } catch (Exception e) {
            log.error("批量新增质素评分配置失败", e);
            return false;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean adminBatchUpdate(QualityScoreBatchDTO batchDTO) {
        try {
            List<DriverQualityScoreConfig> dimensions = batchDTO.getDimensions();
            if (dimensions == null || dimensions.isEmpty()) {
                return false;
            }

            for (DriverQualityScoreConfig dimensionConfig : dimensions) {
                if (dimensionConfig.getId() != null) {
                    driverQualityScoreConfigMapper.updateById(dimensionConfig);
                }
            }
            return true;
        } catch (Exception e) {
            log.error("批量更新质素评分配置失败", e);
            return false;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean adminBatchDelete(List<Integer> dimensionIds) {
        try {
            if (dimensionIds == null || dimensionIds.isEmpty()) {
                return false;
            }

            for (Integer dimensionId : dimensionIds) {
                driverQualityScoreConfigMapper.deleteById(dimensionId);
            }
            return true;
        } catch (Exception e) {
            log.error("批量删除质素评分配置失败", e);
            return false;
        }
    }

    @Override
    public IPage<DriverQualityScoreConfig> adminListDimension(Integer page, Integer pageSize, String dimensionName) {
        try {
            LambdaQueryWrapper<DriverQualityScoreConfig> queryWrapper = new LambdaQueryWrapper<>();
            if (dimensionName != null && !dimensionName.isEmpty()) {
                queryWrapper.like(DriverQualityScoreConfig::getDimensionName, dimensionName);
            }
            queryWrapper.orderByDesc(DriverQualityScoreConfig::getId);

            Page<DriverQualityScoreConfig> pageParam = new Page<>(page, pageSize);
            return driverQualityScoreConfigMapper.selectPage(pageParam, queryWrapper);
        } catch (Exception e) {
            log.error("查询评分维度配置列表失败", e);
            return new Page<>();
        }
    }

    @Override
    public DriverQualityScoreConfig adminDetailDimension(Integer id) {
        try {
            return driverQualityScoreConfigMapper.selectById(id);
        } catch (Exception e) {
            log.error("查询评分维度配置详情失败", e);
            return null;
        }
    }

    @Override
    public boolean adminAddDimension(DriverQualityScoreConfig config) {
        try {
            return driverQualityScoreConfigMapper.insert(config) > 0;
        } catch (Exception e) {
            log.error("新增评分维度配置失败", e);
            return false;
        }
    }

    @Override
    public boolean adminUpdateDimension(DriverQualityScoreConfig config) {
        try {
            return driverQualityScoreConfigMapper.updateById(config) > 0;
        } catch (Exception e) {
            log.error("更新评分维度配置失败", e);
            return false;
        }
    }

    @Override
    public boolean adminDeleteDimension(Integer id) {
        try {
            return driverQualityScoreConfigMapper.deleteById(id) > 0;
        } catch (Exception e) {
            log.error("删除评分维度配置失败", e);
            return false;
        }
    }
}