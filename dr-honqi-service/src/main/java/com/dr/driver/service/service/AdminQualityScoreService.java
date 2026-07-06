package com.dr.driver.service.service;

import com.dr.driver.service.dto.QualityScoreBatchDTO;
import com.dr.driver.service.entity.DriverQualityScoreConfig;
import com.baomidou.mybatisplus.core.metadata.IPage;

import java.util.List;

/**
 * 后台管理质素评分服务接口
 */
public interface AdminQualityScoreService {

    // ==================== 批量操作方法 ====================

    /**
     * 获取质素评分配置树形结构列表
     * @return 树形结构列表
     */
    List<DriverQualityScoreConfig> adminListTree();

    /**
     * 批量新增质素评分配置
     * @param batchDTO 批量操作数据
     * @return 是否成功
     */
    boolean adminBatchAdd(QualityScoreBatchDTO batchDTO);

    /**
     * 批量更新质素评分配置
     * @param batchDTO 批量操作数据
     * @return 是否成功
     */
    boolean adminBatchUpdate(QualityScoreBatchDTO batchDTO);

    /**
     * 批量删除质素评分配置
     * @param dimensionIds 维度配置ID列表
     * @return 是否成功
     */
    boolean adminBatchDelete(List<Integer> dimensionIds);

    // ==================== 维度配置操作方法 ====================

    /**
     * 查询评分维度配置列表
     * @param page 页码
     * @param pageSize 每页大小
     * @param dimensionName 维度名称
     * @return 分页结果
     */
    IPage<DriverQualityScoreConfig> adminListDimension(Integer page, Integer pageSize, String dimensionName);

    /**
     * 查询评分维度配置详情
     * @param id 维度配置ID
     * @return 维度配置
     */
    DriverQualityScoreConfig adminDetailDimension(Integer id);

    /**
     * 新增评分维度配置
     * @param config 维度配置
     * @return 是否成功
     */
    boolean adminAddDimension(DriverQualityScoreConfig config);

    /**
     * 更新评分维度配置
     * @param config 维度配置
     * @return 是否成功
     */
    boolean adminUpdateDimension(DriverQualityScoreConfig config);

    /**
     * 删除评分维度配置
     * @param id 维度配置ID
     * @return 是否成功
     */
    boolean adminDeleteDimension(Integer id);
}
