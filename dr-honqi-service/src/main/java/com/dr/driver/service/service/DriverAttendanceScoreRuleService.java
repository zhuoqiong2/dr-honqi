package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.service.entity.DriverAttendanceScoreRule;

import java.util.List;

/**
 * 出勤活跃度评分规则表 Service
 */
public interface DriverAttendanceScoreRuleService extends IService<DriverAttendanceScoreRule> {

    /**
     * 获取当前生效的出勤活跃度评分规则
     * @return 规则列表
     */
    List<DriverAttendanceScoreRule> getActiveRules();

}
