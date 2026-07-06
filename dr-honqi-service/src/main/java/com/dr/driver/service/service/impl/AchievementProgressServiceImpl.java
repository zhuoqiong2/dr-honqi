package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.service.entity.AchievementProgress;
import com.dr.driver.service.mapper.AchievementProgressMapper;
import com.dr.driver.service.service.AchievementProgressService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 成就进度服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AchievementProgressServiceImpl extends ServiceImpl<AchievementProgressMapper, AchievementProgress> implements AchievementProgressService {

    // 状态常量
    private static final int STATUS_IN_PROGRESS = 0;  // 进行中
    private static final int STATUS_COMPLETED = 1;  // 已完成
    private static final int STATUS_CLAIMED = 2;     // 已领取奖励

    @Override
    public List<AchievementProgress> getByDriverId(Long driverId) {
        return baseMapper.getByUserId(driverId);
    }

    @Override
    public AchievementProgress getByDriverIdAndCode(Long driverId, String achievementCode) {
        return baseMapper.getByUserIdAndCode(driverId, achievementCode);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateProgress(Long driverId, String achievementCode, Integer currentValue) {
        AchievementProgress progress = getByDriverIdAndCode(driverId, achievementCode);

        if (progress == null) {
            // 创建新的进度记录
            progress = new AchievementProgress();
            progress.setDriverId(driverId);
            progress.setAchievementCode(achievementCode);
            progress.setCurrentValue(currentValue);
            progress.setStatus(STATUS_IN_PROGRESS);
            progress.setCreateTime(LocalDateTime.now());
            progress.setUpdateTime(LocalDateTime.now());
            log.info("创建成就进度: driverId={}, achievementCode={}, currentValue={}", driverId, achievementCode, currentValue);
            return save(progress);
        } else if (progress.getStatus() == STATUS_CLAIMED) {
            // 已领取奖励的成就不再更新
            log.info("成就已领取奖励，跳过更新: driverId={}, achievementCode={}", driverId, achievementCode);
            return true;
        } else {
            // 更新进度
            progress.setCurrentValue(currentValue);
            progress.setUpdateTime(LocalDateTime.now());
            log.info("更新成就进度: driverId={}, achievementCode={}, currentValue={}", driverId, achievementCode, currentValue);
            return updateById(progress);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean markAsCompleted(Long driverId, String achievementCode) {
        AchievementProgress progress = getByDriverIdAndCode(driverId, achievementCode);

        if (progress == null) {
            log.warn("成就进度不存在，无法标记完成: driverId={}, achievementCode={}", driverId, achievementCode);
            return false;
        }

        if (progress.getStatus() == STATUS_CLAIMED) {
            log.info("成就已领取奖励: driverId={}, achievementCode={}", driverId, achievementCode);
            return true;
        }

        progress.setStatus(STATUS_COMPLETED);
        progress.setCompletedTime(LocalDateTime.now());
        progress.setUpdateTime(LocalDateTime.now());
        log.info("标记成就为已完成: driverId={}, achievementCode={}", driverId, achievementCode);
        return updateById(progress);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean markAsClaimed(Long driverId, String achievementCode) {
        AchievementProgress progress = getByDriverIdAndCode(driverId, achievementCode);

        if (progress == null) {
            log.warn("成就进度不存在，无法标记领取: driverId={}, achievementCode={}", driverId, achievementCode);
            return false;
        }

        progress.setStatus(STATUS_CLAIMED);
        progress.setClaimTime(LocalDateTime.now());
        progress.setUpdateTime(LocalDateTime.now());
        log.info("标记成就为已领取奖励: driverId={}, achievementCode={}", driverId, achievementCode);
        return updateById(progress);
    }

    @Override
    public List<AchievementProgress> getCompletedAchievements(Long driverId) {
        LambdaQueryWrapper<AchievementProgress> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AchievementProgress::getDriverId, driverId);
        wrapper.eq(AchievementProgress::getStatus, STATUS_COMPLETED);
        wrapper.or(w -> w.eq(AchievementProgress::getStatus, STATUS_CLAIMED));
        wrapper.orderByDesc(AchievementProgress::getCompletedTime);
        return list(wrapper);
    }

    @Override
    public List<AchievementProgress> getClaimableAchievements(Long driverId) {
        LambdaQueryWrapper<AchievementProgress> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AchievementProgress::getDriverId, driverId);
        wrapper.eq(AchievementProgress::getStatus, STATUS_COMPLETED);
        wrapper.orderByDesc(AchievementProgress::getCompletedTime);
        return list(wrapper);
    }
}
