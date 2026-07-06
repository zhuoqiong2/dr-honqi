package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.service.entity.DriverAttendanceScoreRule;
import com.dr.driver.service.mapper.DriverAttendanceScoreRuleMapper;
import com.dr.driver.service.service.DriverAttendanceScoreRuleService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 出勤活跃度评分规则表 Service 实现
 */
@Slf4j
@Service
public class DriverAttendanceScoreRuleServiceImpl extends ServiceImpl<DriverAttendanceScoreRuleMapper, DriverAttendanceScoreRule> implements DriverAttendanceScoreRuleService {

    @Override
    public List<DriverAttendanceScoreRule> getActiveRules() {
        QueryWrapper<DriverAttendanceScoreRule> wrapper = new QueryWrapper<>();
        wrapper.eq("is_active", 1);
        wrapper.and(w -> w.isNull("effective_start_time")
                .or().le("effective_start_time", LocalDateTime.now()));
        wrapper.and(w -> w.isNull("effective_end_time")
                .or().ge("effective_end_time", LocalDateTime.now()));
        wrapper.orderByAsc("priority");

        List<DriverAttendanceScoreRule> rules = this.list(wrapper);
        log.debug("获取到当前生效的出勤活跃度评分规则：{}", rules.size());
        return rules;
    }

}
