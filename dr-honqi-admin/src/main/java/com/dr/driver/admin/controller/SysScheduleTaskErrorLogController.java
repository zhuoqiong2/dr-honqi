package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.common.common.annotation.RequirePermission;
import com.dr.driver.service.entity.SysScheduleTaskErrorLog;
import com.dr.driver.service.service.SysScheduleTaskErrorLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dr.driver.common.common.util.PageUtil;
import com.dr.driver.admin.dto.request.SysScheduleTaskErrorLogQueryDTO;

import javax.validation.Valid;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

/**
 * <p>
 * 定时任务异常日志管理
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-28
 */
@Tag(name = "定时任务异常日志管理")
@RestController
@RequestMapping("/scheduleError")
@RequiredArgsConstructor
public class SysScheduleTaskErrorLogController {

    private final SysScheduleTaskErrorLogService sysScheduleTaskErrorLogService;

    @PostMapping("/list")
    @Operation(summary = "获取定时任务异常日志列表")
    @TokenRequired
    public ApiResult<IPage<SysScheduleTaskErrorLog>> list(@Valid @RequestBody SysScheduleTaskErrorLogQueryDTO queryDTO) {
        // 获取分页参数
        Integer page = queryDTO.getPage();
        Integer pageSize = queryDTO.getPageSize();
        
        // 构建查询参数
        Map<String, Object> params = new HashMap<>();
        params.put("taskCode", queryDTO.getTaskCode());
        params.put("handleStatus", queryDTO.getHandleStatus());
        params.put("startTime", queryDTO.getStartTime());
        params.put("endTime", queryDTO.getEndTime());
        
        // 分页查询
        Page<SysScheduleTaskErrorLog> pageObject = PageUtil.createPage(page, pageSize);
        IPage<SysScheduleTaskErrorLog> resultPage = sysScheduleTaskErrorLogService.adminScheduleTaskErrorLogPage(pageObject, params);
        
        return ApiResult.success(resultPage);
    }



}
