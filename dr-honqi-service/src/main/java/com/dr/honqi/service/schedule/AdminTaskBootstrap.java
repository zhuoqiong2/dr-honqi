package com.dr.honqi.service.schedule;

import com.dr.honqi.service.schedule.executor.*;
import com.dr.honqi.service.schedule.util.TokenUtil;
import com.dr.honqi.common.clients.iots.strategy.IoTSBusinessDetailStrategy;
import com.dr.honqi.common.clients.iots.strategy.IoTSAdasAlarmStrategy;
import com.dr.honqi.common.clients.dragonrisehk.strategy.AppViewVehicleStrategy;
import com.dr.honqi.common.clients.dragonrisehk.strategy.AppHistoricalDataStrategy;
import com.dr.honqi.common.clients.dragonrisehk.strategy.AppRwaCaptureFaceStrategy;
import com.dr.honqi.service.service.*;
import com.dr.honqi.service.mapper.DriverVehicleOrderEventDetailMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 定时任务启动器
 * 用于在应用启动时初始化定时任务功能
 * 注意：此类仅在Admin服务中使用，App服务不应加载此类
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class AdminTaskBootstrap {

    private final TaskService taskService;
    private final ApplicationContext applicationContext;

    /**
     * 全局线程池，供定时任务使用
     */
    @Bean(name = "taskExecutor")
    public Executor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(10);
        executor.setMaxPoolSize(20);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("task-executor-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);
        executor.initialize();
        return executor;
    }

    @Bean
    public ApplicationRunner taskBootstrapRunner() {
        return args -> {
            try {
                String[] activeProfiles = applicationContext.getEnvironment().getActiveProfiles();
                boolean isAdminProfile = false;
                for (String profile : activeProfiles) {
                    if ("admin".equals(profile)) {
                        isAdminProfile = true;
                        break;
                    }
                }

                if (isAdminProfile) {
                    TaskExecutorFactory.setTaskService(taskService);
                    registerTaskExecutors();

                    try {
                        taskService.startAllEnabledTasks();
                        log.info("定时任务启动完成");
                    } catch (Exception e) {
                        log.warn("定时任务启动失败，可能是数据库表结构不存在，跳过任务启动: {}", e.getMessage());
                    }

                    log.info("任务引导完成");
                } else {
                    log.info("当前环境不是admin，跳过任务引导");
                }
            } catch (Exception e) {
                log.warn("任务引导失败，跳过任务启动: {}", e.getMessage());
            }
        };
    }

    private void registerTaskExecutors() {
        // 注册测试任务执行器
        TaskExecutor testTaskExecutor = new TestTaskExecutor();
        TaskExecutorFactory.registerExecutor("test", testTaskExecutor);

        // 注册IoTS商业详情任务执行器
        BjbBusinessDetailTaskExecutor bjbBusinessDetailTaskExecutor = new BjbBusinessDetailTaskExecutor(
                applicationContext.getBean(OrderService.class),
                applicationContext.getBean(DriverVehicleOrderDetailService.class),
                applicationContext.getBean(DriverVehicleOrderEventDetailService.class),
                applicationContext.getBean(DriverVehicleOrderService.class),
                applicationContext.getBean(IoTSBusinessDetailStrategy.class),
                applicationContext.getBean(TokenUtil.class)
        );
        TaskExecutorFactory.registerExecutor("BJB_BUSINESS_DETAIL", bjbBusinessDetailTaskExecutor);

        // 注册IoTS ADAS报警任务执行器
        AdasAlarmTaskExecutor adasAlarmTaskExecutor = new AdasAlarmTaskExecutor(
                applicationContext.getBean(OrderService.class),
                applicationContext.getBean(IoTSAdasAlarmStrategy.class),
                applicationContext.getBean(TokenUtil.class),
                applicationContext.getBean(DriverVehicleOrderAlarmDetailService.class)
        );
        TaskExecutorFactory.registerExecutor("ADAS_ALARM", adasAlarmTaskExecutor);

        // 注册成就系统年度收益计算任务执行器
        AchievementAnnualRewardTaskExecutor achievementAnnualRewardTaskExecutor = new AchievementAnnualRewardTaskExecutor(
                applicationContext.getBean(AchievementService.class)
        );
        TaskExecutorFactory.registerExecutor("ACHIEVEMENT_ANNUAL_REWARD", achievementAnnualRewardTaskExecutor);

        // 注册降级影响计算任务执行器
        AccidentImpactTaskExecutor accidentImpactTaskExecutor = new AccidentImpactTaskExecutor(
                applicationContext.getBean(AccidentImpactService.class)
        );
        TaskExecutorFactory.registerExecutor("ACCIDENT_IMPACT", accidentImpactTaskExecutor);

        // 注册质量评分计算任务执行器
        QualityScoreTaskExecutor qualityScoreTaskExecutor = new QualityScoreTaskExecutor(
                applicationContext.getBean(DriverQualityScoreSummaryService.class),
                applicationContext.getBean(DriverUserService.class)
        );
        TaskExecutorFactory.registerExecutor("QUALITY_SCORE", qualityScoreTaskExecutor);

        // 注册月度质量评分计算任务执行器
        MonthlyQualityScoreTaskExecutor monthlyQualityScoreTaskExecutor = new MonthlyQualityScoreTaskExecutor(
                applicationContext.getBean(DriverQualityScoreMonthlyService.class),
                applicationContext.getBean(DriverUserService.class)
        );
        TaskExecutorFactory.registerExecutor("QUALITY_SCORE_MONTHLY", monthlyQualityScoreTaskExecutor);

        // 注册RWB产出计算任务执行器
        RwbOutputTaskExecutor rwbOutputTaskExecutor = new RwbOutputTaskExecutor(
                applicationContext.getBean(DriverRwbSummaryService.class),
                applicationContext.getBean(DriverUserService.class)
        );
        TaskExecutorFactory.registerExecutor("RWB_OUTPUT", rwbOutputTaskExecutor);

        // 注册每日RWB产出计算任务执行器
        RwbDailyOutputTaskExecutor rwbDailyOutputTaskExecutor = applicationContext.getBean(RwbDailyOutputTaskExecutor.class);
        TaskExecutorFactory.registerExecutor("RWB_DAILY_OUTPUT", rwbDailyOutputTaskExecutor);

        // 注册POS挖矿RWB产出任务执行器
        RwbPosOutputTaskExecutor rwbPosOutputTaskExecutor = applicationContext.getBean(RwbPosOutputTaskExecutor.class);
        TaskExecutorFactory.registerExecutor("RWB_POS_OUTPUT", rwbPosOutputTaskExecutor);

        // 注册里程挖矿RWB产出任务执行器
        RwbMileageOutputTaskExecutor rwbMileageOutputTaskExecutor = applicationContext.getBean(RwbMileageOutputTaskExecutor.class);
        TaskExecutorFactory.registerExecutor("RWB_MILEAGE_OUTPUT", rwbMileageOutputTaskExecutor);

        // 注册换电奖励RWB产出任务执行器
        RwbBatterySwapOutputTaskExecutor rwbBatterySwapOutputTaskExecutor = applicationContext.getBean(RwbBatterySwapOutputTaskExecutor.class);
        TaskExecutorFactory.registerExecutor("RWB_BATTERY_SWAP_OUTPUT", rwbBatterySwapOutputTaskExecutor);

        // 注册削峰填谷计算任务执行器
        PeakShavingTaskExecutor peakShavingTaskExecutor = new PeakShavingTaskExecutor(
                applicationContext.getBean(PeakShavingService.class)
        );
        TaskExecutorFactory.registerExecutor("PEAK_SHAVING", peakShavingTaskExecutor);

        // 注册App车辆信息同步任务执行器
        BjbVehicleInfoTaskExecutor bjbVehicleInfoTaskExecutor = new BjbVehicleInfoTaskExecutor(
                applicationContext.getBean(VehicleHonqiService.class),
                applicationContext.getBean(AppViewVehicleStrategy.class)
        );
        TaskExecutorFactory.registerExecutor("BJB_VEHICLE_INFO", bjbVehicleInfoTaskExecutor);

        // 注册App历史轨迹数据同步任务执行器
        BjbVehicleHistoryTaskExecutor bjbVehicleHistoryTaskExecutor = new BjbVehicleHistoryTaskExecutor(
                applicationContext.getBean(OrderService.class),
                applicationContext.getBean(DriverVehicleOrderEventDetailService.class),
                applicationContext.getBean(DriverVehicleOrderEventDetailMapper.class),
                applicationContext.getBean(AppHistoricalDataStrategy.class),
                applicationContext.getBean("redisTemplate", RedisTemplate.class)
        );
        TaskExecutorFactory.registerExecutor("BJB_VEHICLE_HISTORY", bjbVehicleHistoryTaskExecutor);

        // 注册日常结算任务（公里数+超速+警报）
        VehicleTripEventTaskExecutor dailySettleTaskExecutor = applicationContext.getBean(VehicleTripEventTaskExecutor.class);
        TaskExecutorFactory.registerExecutor("VEHICLE_TRIP_EVENT", dailySettleTaskExecutor);

        // 注册POS结算任务执行器
        PosSettleTaskExecutor posSettleTaskExecutor = applicationContext.getBean(PosSettleTaskExecutor.class);
        TaskExecutorFactory.registerExecutor("POS_SETTLE", posSettleTaskExecutor);

        // 注册App RWA抓拍摄像任务执行器
        RwaCaptureFaceTaskExecutor rwaCaptureFaceTaskExecutor = new RwaCaptureFaceTaskExecutor(
                applicationContext.getBean(AppRwaCaptureFaceStrategy.class),
                applicationContext.getBean(FaceRecognitionService.class),
                applicationContext.getBean(DriverUserService.class),
                applicationContext.getBean(DriverRwaFaceComparisonRecordService.class),
                applicationContext.getBean(VehicleHonqiService.class),
                applicationContext.getBean(DriverVehicleOrderService.class),
                applicationContext.getBean(UploadService.class)
        );
        TaskExecutorFactory.registerExecutor("RWA_CAPTURE_FACE", rwaCaptureFaceTaskExecutor);

        // 注册司机等级晋升任务执行器
        DriverLevelPromotionTaskExecutor driverLevelPromotionTaskExecutor = applicationContext.getBean(DriverLevelPromotionTaskExecutor.class);
        TaskExecutorFactory.registerExecutor("DRIVER_LEVEL_PROMOTION", driverLevelPromotionTaskExecutor);

        // 注册RWB产出结算任务执行器
        RwbSettlementTaskExecutor rwbSettlementTaskExecutor = applicationContext.getBean(RwbSettlementTaskExecutor.class);
        TaskExecutorFactory.registerExecutor("RWB_SETTLEMENT", rwbSettlementTaskExecutor);

        // 注册累计数据计算任务执行器
        CumulativeDataTaskExecutor cumulativeDataTaskExecutor = applicationContext.getBean(CumulativeDataTaskExecutor.class);
        TaskExecutorFactory.registerExecutor("CUMULATIVE_DATA", cumulativeDataTaskExecutor);

        // 注册月度数据换算任务执行器
        MonthlyStatsConvertTaskExecutor monthlyStatsConvertTaskExecutor = applicationContext.getBean(MonthlyStatsConvertTaskExecutor.class);
        TaskExecutorFactory.registerExecutor("MONTHLY_STATS_CONVERT", monthlyStatsConvertTaskExecutor);

        // 注册ChargingHub配额同步任务执行器
        ChargingHubQuotaSyncTaskExecutor chargingHubQuotaSyncTaskExecutor = applicationContext.getBean(ChargingHubQuotaSyncTaskExecutor.class);
        TaskExecutorFactory.registerExecutor("CHARGING_HUB_QUOTA_SYNC", chargingHubQuotaSyncTaskExecutor);

        // 注册ChargingHub优惠券状态同步任务执行器
        ChargingHubCouponStatusSyncTaskExecutor chargingHubCouponStatusSyncTaskExecutor = applicationContext.getBean(ChargingHubCouponStatusSyncTaskExecutor.class);
        TaskExecutorFactory.registerExecutor("CHARGING_HUB_COUPON_STATUS_SYNC", chargingHubCouponStatusSyncTaskExecutor);

        // 注册订单里程分割任务执行器
        OrderSplitTaskExecutor orderSplitTaskExecutor = new OrderSplitTaskExecutor(
                applicationContext.getBean(DriverVehicleOrderEventDetailService.class),
                applicationContext.getBean(DriverVehicleOrderService.class),
                applicationContext.getBean(AppHistoricalDataStrategy.class),
                applicationContext.getBean(VehicleHonqiService.class)
        );
        TaskExecutorFactory.registerExecutor("ORDER_SPLIT", orderSplitTaskExecutor);

        log.info("任务执行器注册完成");
    }
}
