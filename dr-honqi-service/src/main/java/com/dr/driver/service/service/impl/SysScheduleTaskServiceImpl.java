package com.dr.driver.service.service.impl;

import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.mapper.SysScheduleTaskMapper;
import com.dr.driver.service.service.SysScheduleTaskService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 定时任务表（精简版） 服务实现类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-28
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysScheduleTaskServiceImpl extends ServiceImpl<SysScheduleTaskMapper, SysScheduleTask> implements SysScheduleTaskService {

}
