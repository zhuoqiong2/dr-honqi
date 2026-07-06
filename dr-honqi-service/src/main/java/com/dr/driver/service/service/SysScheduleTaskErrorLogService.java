package com.dr.driver.service.service;

import com.dr.driver.service.entity.SysScheduleTaskErrorLog;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.Map;

/**
 * <p>
 * 定时任务异常日志表 服务类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-28
 */
public interface SysScheduleTaskErrorLogService extends IService<SysScheduleTaskErrorLog> {

    /**
     * 分页查询定时任务异常日志列表（带条件）
     * @param page 分页对象
     * @param params 查询条件
     * @return 分页结果
     */
    IPage<SysScheduleTaskErrorLog> adminScheduleTaskErrorLogPage(Page<SysScheduleTaskErrorLog> page, Map<String, Object> params);

}

