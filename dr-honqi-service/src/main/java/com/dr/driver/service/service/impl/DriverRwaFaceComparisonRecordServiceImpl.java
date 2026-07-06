package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.service.entity.DriverRwaFaceComparisonRecord;
import com.dr.driver.service.mapper.DriverRwaFaceComparisonRecordMapper;
import com.dr.driver.service.service.DriverRwaFaceComparisonRecordService;
import com.dr.driver.service.service.DriverUserService;
import com.dr.driver.common.common.dto.PageDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * RWA人脸比较记录服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverRwaFaceComparisonRecordServiceImpl extends ServiceImpl<DriverRwaFaceComparisonRecordMapper, DriverRwaFaceComparisonRecord>
        implements DriverRwaFaceComparisonRecordService {

    private final DriverUserService driverUserService;

    @Override
    public PageDTO<DriverRwaFaceComparisonRecord> pageQuery(PageDTO<DriverRwaFaceComparisonRecord> pageDTO, String vid, Integer matchStatus) {
        // 构建查询条件
        LambdaQueryWrapper<DriverRwaFaceComparisonRecord> queryWrapper = new LambdaQueryWrapper<>();
        
        // 按车牌号查询
        if (vid != null && !vid.isEmpty()) {
            queryWrapper.like(DriverRwaFaceComparisonRecord::getVid, vid);
        }
        
        // 按匹配状态查询
        if (matchStatus != null) {
            queryWrapper.eq(DriverRwaFaceComparisonRecord::getMatchStatus, matchStatus);
        }
        
        // 按创建时间倒序
        queryWrapper.orderByDesc(DriverRwaFaceComparisonRecord::getCreateTime);
        
        // 分页查询
        IPage<DriverRwaFaceComparisonRecord> page = baseMapper.selectPage(
                new Page<>(pageDTO.getPage(), pageDTO.getPageSize()),
                queryWrapper
        );
        
        // 填充司机信息
        page.getRecords().forEach(record -> {
            if (record.getDriverId() != null) {
                record.setDriverUser(driverUserService.getById(record.getDriverId()));
            }
        });
        
        // 构建返回结果
        PageDTO<DriverRwaFaceComparisonRecord> result = new PageDTO<>();
        result.setPage(pageDTO.getPage());
        result.setPageSize(pageDTO.getPageSize());
        result.setTotal((int) page.getTotal());
        result.setRecords(page.getRecords());
        
        return result;
    }

    @Override
    public boolean saveRecord(DriverRwaFaceComparisonRecord record) {
        try {
            boolean saved = save(record);
            if (saved) {
                log.info("保存RWA人脸比较记录成功，ID: {}", record.getId());
            } else {
                log.warn("保存RWA人脸比较记录失败");
            }
            return saved;
        } catch (Exception e) {
            log.error("保存RWA人脸比较记录异常: {}", e.getMessage(), e);
            return false;
        }
    }
}
