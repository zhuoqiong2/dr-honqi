package com.dr.driver.service.service.impl;

import com.dr.driver.service.entity.SysScheduleTaskErrorLog;
import com.dr.driver.service.mapper.SysScheduleTaskErrorLogMapper;
import com.dr.driver.service.service.SysScheduleTaskErrorLogService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.util.Map;

/**
 * <p>
 * 定时任务异常日志表 服务实现类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-28
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysScheduleTaskErrorLogServiceImpl extends ServiceImpl<SysScheduleTaskErrorLogMapper, SysScheduleTaskErrorLog> implements SysScheduleTaskErrorLogService {

    @Override
    public IPage<SysScheduleTaskErrorLog> adminScheduleTaskErrorLogPage(Page<SysScheduleTaskErrorLog> page, Map<String, Object> params) {
        // 构建查询条件
        LambdaQueryWrapper<SysScheduleTaskErrorLog> queryWrapper = new LambdaQueryWrapper<>();
        
        // 按任务编码查询
        if (params.containsKey("taskCode") && params.get("taskCode") != null && !params.get("taskCode").toString().isEmpty()) {
            queryWrapper.eq(SysScheduleTaskErrorLog::getTaskCode, params.get("taskCode"));
        }

        // 按执行时间范围查询
        if (params.containsKey("startTime") && params.get("startTime") != null && !params.get("startTime").toString().isEmpty()) {
            queryWrapper.ge(SysScheduleTaskErrorLog::getExecTime, params.get("startTime"));
        }
        if (params.containsKey("endTime") && params.get("endTime") != null && !params.get("endTime").toString().isEmpty()) {
            queryWrapper.le(SysScheduleTaskErrorLog::getExecTime, params.get("endTime"));
        }
        
        // 按创建时间倒序排序
        queryWrapper.orderByDesc(SysScheduleTaskErrorLog::getCreateTime);
        
        return this.page(page, queryWrapper);
    }

}
