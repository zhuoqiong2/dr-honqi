package com.dr.driver.service.service.impl;

import com.dr.driver.common.common.dto.response.app.DriverLevelBenefitResponse;
import com.dr.driver.common.common.dto.response.app.DriverLevelChargingBenefitResponse;
import com.dr.driver.common.common.dto.response.app.DriverLevelDetailResponse;
import com.dr.driver.common.common.dto.response.app.DriverLevelExchangeRateResponse;
import com.dr.driver.common.common.dto.response.app.DriverLevelOtherBenefitResponse;
import com.dr.driver.common.common.dto.response.app.DriverLevelPromotionConditionResponse;
import com.dr.driver.common.common.dto.response.app.DriverLevelPromotionProgressResponse;
import com.dr.driver.common.common.dto.response.app.DriverLevelRwbBenefitResponse;
import com.dr.driver.service.entity.DriverCumulativeData;
import com.dr.driver.service.entity.DriverLevelConfig;
import com.dr.driver.service.entity.DriverLevelPromotion;
import com.dr.driver.service.mapper.DriverLevelPromotionMapper;
import com.dr.driver.service.entity.DriverQualityScoreSummary;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.service.DriverCumulativeDataService;
import com.dr.driver.service.service.DriverLevelConfigService;
import com.dr.driver.service.service.DriverLevelService;
import com.dr.driver.service.service.DriverQualityScoreSummaryService;
import com.dr.driver.service.service.DriverUserService;
import com.dr.driver.service.service.OrderService;
import com.dr.driver.service.service.VehicleChargeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 司机等级服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverLevelServiceImpl implements DriverLevelService {

    private final DriverLevelConfigService driverLevelConfigService;
    private final DriverUserService driverUserService;
    private final DriverCumulativeDataService cumulativeDataService;
    private final DriverQualityScoreSummaryService qualityScoreSummaryService;
    private final OrderService orderService;
    private final VehicleChargeService vehicleChargeService;
    private final DriverLevelPromotionMapper driverLevelPromotionMapper;

    @Override
    public List<DriverLevelConfig> getAllLevels() {
        try {
            List<DriverLevelConfig> levels = driverLevelConfigService.getAllActiveLevels();
            log.info("查询所有等级配置成功，数量: {}", levels.size());
            return levels;
        } catch (Exception e) {
            log.error("查询所有等级配置失败: {}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    @Override
    public DriverLevelConfig getLevelByLevel(Integer level) {
        try {
            DriverLevelConfig config = driverLevelConfigService.getByLevel(level);
            log.info("根据等级查询配置成功，等级: {}", level);
            return config;
        } catch (Exception e) {
            log.error("根据等级查询配置失败，等级: {}, 错误: {}", level, e.getMessage(), e);
            return null;
        }
    }

    @Override
    public DriverLevelDetailResponse getLevelDetail(Integer level) {
        try {
            DriverLevelConfig config = getLevelByLevel(level);
            if (config == null) {
                log.warn("等级配置不存在，等级: {}", level);
                return null;
            }

            DriverLevelDetailResponse response = new DriverLevelDetailResponse();
            BeanUtils.copyProperties(config, response);

            // 构建权益列表
            List<DriverLevelDetailResponse.BenefitInfo> benefits = buildBenefits(config);
            response.setBenefits(benefits);

            log.info("获取等级详情成功，等级: {}", level);
            return response;
        } catch (Exception e) {
            log.error("获取等级详情失败，等级: {}, 错误: {}", level, e.getMessage(), e);
            return null;
        }
    }

    @Override
    public List<DriverLevelDetailResponse> getAllLevelDetails() {
        try {
            List<DriverLevelDetailResponse> details = new ArrayList<>();

            // 获取所有等级配置
            List<DriverLevelConfig> levels = getAllLevels();

            // 为每个等级构建详情
            for (DriverLevelConfig config : levels) {
                DriverLevelDetailResponse response = new DriverLevelDetailResponse();
                BeanUtils.copyProperties(config, response);

                // 构建权益列表
                List<DriverLevelDetailResponse.BenefitInfo> benefits = buildBenefits(config);
                response.setBenefits(benefits);

                details.add(response);
            }

            log.info("获取所有等级详情成功，数量: {}", details.size());
            return details;
        } catch (Exception e) {
            log.error("获取所有等级详情失败: {}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    /**
     * 构建权益列表
     */
    private List<DriverLevelDetailResponse.BenefitInfo> buildBenefits(DriverLevelConfig config) {
        List<DriverLevelDetailResponse.BenefitInfo> benefits = new ArrayList<>();

        if (config.getChargingDiscount() != null && config.getChargingDiscount() < 100) {
            DriverLevelDetailResponse.BenefitInfo benefit = new DriverLevelDetailResponse.BenefitInfo();
            benefit.setName("充电折扣");
            benefit.setDescription("充电享受" + config.getChargingDiscount() + "%折扣");
            benefits.add(benefit);
        }

        if (config.getFreeElectricLimit() != null && config.getFreeElectricLimit() > 0) {
            DriverLevelDetailResponse.BenefitInfo benefit = new DriverLevelDetailResponse.BenefitInfo();
            benefit.setName("每日免费电度");
            benefit.setDescription("每日免费" + config.getFreeElectricLimit() + "度电");
            benefits.add(benefit);
        }

        if (config.getHasExclusiveService() != null && config.getHasExclusiveService() == 1) {
            DriverLevelDetailResponse.BenefitInfo benefit = new DriverLevelDetailResponse.BenefitInfo();
            benefit.setName("专属客服");
            benefit.setDescription("享受专属客服服务");
            benefits.add(benefit);
        }

        if (config.getHasBadge() != null && config.getHasBadge() == 1) {
            DriverLevelDetailResponse.BenefitInfo benefit = new DriverLevelDetailResponse.BenefitInfo();
            benefit.setName("实体徽章");
            benefit.setDescription("获得等级实体徽章");
            benefits.add(benefit);
        }

        if (config.getHasAnnualEvent() != null && config.getHasAnnualEvent() == 1) {
            DriverLevelDetailResponse.BenefitInfo benefit = new DriverLevelDetailResponse.BenefitInfo();
            benefit.setName("年度活动");
            benefit.setDescription("参与年度专属活动");
            benefits.add(benefit);
        }

        if (config.getHasRwaQualification() != null && config.getHasRwaQualification() == 1) {
            DriverLevelDetailResponse.BenefitInfo benefit = new DriverLevelDetailResponse.BenefitInfo();
            benefit.setName("RWA转换资格");
            benefit.setDescription("享受RWA代币转换资格");
            benefits.add(benefit);
        }

        return benefits;
    }

    @Override
    public List<DriverLevelPromotionConditionResponse> getAllPromotionConditions() {
        try {
            List<DriverLevelPromotionConditionResponse> list = new ArrayList<>();
            List<DriverLevelConfig> levels = getAllLevels();

            for (DriverLevelConfig config : levels) {
                DriverLevelPromotionConditionResponse response = new DriverLevelPromotionConditionResponse();
                BeanUtils.copyProperties(config, response);
                list.add(response);
            }

            log.info("获取所有等级晋升条件成功，数量: {}", list.size());
            return list;
        } catch (Exception e) {
            log.error("获取所有等级晋升条件失败: {}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<DriverLevelPromotionConditionResponse> getAllPromotionConditionsFromPromotion() {
        try {
            List<DriverLevelPromotionConditionResponse> list = new ArrayList<>();
            List<DriverLevelPromotion> promotions = driverLevelPromotionMapper.selectList(null);

            for (DriverLevelPromotion promo : promotions) {
                DriverLevelPromotionConditionResponse response = new DriverLevelPromotionConditionResponse();
                response.setLevel(promo.getLevel());
                response.setLevelName(promo.getLevelName());
                // 维持条件
                response.setMaintainMonthlyShifts(promo.getMaintainMonthlyShifts());
                response.setMaintainQualityScore(promo.getMaintainQualityScore());
                response.setMaintainPosAmount(promo.getMaintainPosAmount());
                list.add(response);
            }

            log.info("从driver_level_promotion表获取所有等级维持条件成功，数量: {}", list.size());
            return list;
        } catch (Exception e) {
            log.error("从driver_level_promotion表获取所有等级晋升条件失败: {}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<DriverLevelBenefitResponse> getAllLevelBenefits() {
        try {
            List<DriverLevelBenefitResponse> list = new ArrayList<>();
            List<DriverLevelConfig> levels = getAllLevels();

            for (DriverLevelConfig config : levels) {
                DriverLevelBenefitResponse response = new DriverLevelBenefitResponse();
                BeanUtils.copyProperties(config, response);
                list.add(response);
            }

            log.info("获取所有等级权益成功，数量: {}", list.size());
            return list;
        } catch (Exception e) {
            log.error("获取所有等级权益失败: {}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<DriverLevelExchangeRateResponse> getAllExchangeRates() {
        try {
            List<DriverLevelExchangeRateResponse> list = new ArrayList<>();
            List<DriverLevelConfig> levels = getAllLevels();

            for (DriverLevelConfig config : levels) {
                DriverLevelExchangeRateResponse response = new DriverLevelExchangeRateResponse();
                response.setLevel(config.getLevel());
                response.setLevelName(config.getLevelName());
                response.setLevelNameEn(config.getLevelNameEn());
                response.setExchangeRate(config.getExchangeRate());
                response.setMonthlyExchangeLimit(config.getMonthlyExchangeLimit());

                // 兑换费率百分比 = exchangeRate / 10 * 100
                if (config.getExchangeRate() != null) {
                    Integer percent = (int) (config.getExchangeRate().doubleValue() / 10.0 * 100);
                    response.setExchangeRatePercent(percent);

                    // 生成说明
                    String desc = config.getExchangeRate().stripTrailingZeros().toPlainString() + " RWB = 1度电";
                    if (config.getMonthlyExchangeLimit() != null) {
                        desc += "，月度上限 " + config.getMonthlyExchangeLimit() + " RWB";
                    }
                    response.setDescription(desc);
                }

                list.add(response);
            }

            log.info("获取所有等级RWB兑换汇率成功，数量: {}", list.size());
            return list;
        } catch (Exception e) {
            log.error("获取所有等级RWB兑换汇率失败: {}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<DriverLevelRwbBenefitResponse> getAllRwbBenefits() {
        try {
            List<DriverLevelRwbBenefitResponse> list = new ArrayList<>();
            List<DriverLevelConfig> levels = getAllLevels();

            for (DriverLevelConfig config : levels) {
                DriverLevelRwbBenefitResponse response = new DriverLevelRwbBenefitResponse();
                response.setLevel(config.getLevel());
                response.setLevelName(config.getLevelName());
                response.setLevelNameEn(config.getLevelNameEn());
                response.setLevelMultiplier(config.getLevelMultiplier());
                response.setMileageRwbRate(config.getMileageRwbRate());

                // 生成说明
                if (config.getLevelMultiplier() != null) {
                    response.setLevelMultiplierDesc(config.getLevelMultiplier().stripTrailingZeros().toPlainString() + "x");
                }
                if (config.getMileageRwbRate() != null) {
                    response.setMileageRwbRateDesc(config.getMileageRwbRate().stripTrailingZeros().toPlainString());
                }

                list.add(response);
            }

            log.info("获取所有等级RWB权益成功，数量: {}", list.size());
            return list;
        } catch (Exception e) {
            log.error("获取所有等级RWB权益失败: {}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<DriverLevelChargingBenefitResponse> getAllChargingBenefits() {
        try {
            List<DriverLevelChargingBenefitResponse> list = new ArrayList<>();
            List<DriverLevelConfig> levels = getAllLevels();

            for (DriverLevelConfig config : levels) {
                DriverLevelChargingBenefitResponse response = new DriverLevelChargingBenefitResponse();
                response.setLevel(config.getLevel());
                response.setLevelName(config.getLevelName());
                response.setLevelNameEn(config.getLevelNameEn());
                response.setChargingDiscount(config.getChargingDiscount());
                response.setExchangeRate(config.getExchangeRate());
                response.setMonthlyExchangeLimit(config.getMonthlyExchangeLimit());
                response.setFreeElectricLimit(config.getFreeElectricLimit());

                // 生成说明
                if (config.getChargingDiscount() != null) {
                    response.setChargingDiscountDesc(config.getChargingDiscount() + "%");
                }
                if (config.getExchangeRate() != null) {
                    String desc = config.getExchangeRate().stripTrailingZeros().toPlainString() + " RWB = 1度电";
                    if (config.getMonthlyExchangeLimit() != null) {
                        desc += "，月度上限 " + config.getMonthlyExchangeLimit() + " RWB";
                    }
                    response.setExchangeRateDesc(desc);
                }
                if (config.getFreeElectricLimit() != null && config.getFreeElectricLimit() > 0) {
                    response.setFreeElectricDesc("每日免费 " + config.getFreeElectricLimit() + " 度电");
                }

                list.add(response);
            }

            log.info("获取所有等级充电权益成功，数量: {}", list.size());
            return list;
        } catch (Exception e) {
            log.error("获取所有等级充电权益失败: {}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<DriverLevelOtherBenefitResponse> getAllOtherBenefits() {
        try {
            List<DriverLevelOtherBenefitResponse> list = new ArrayList<>();
            List<DriverLevelConfig> levels = getAllLevels();

            for (DriverLevelConfig config : levels) {
                DriverLevelOtherBenefitResponse response = new DriverLevelOtherBenefitResponse();
                response.setLevel(config.getLevel());
                response.setLevelName(config.getLevelName());
                response.setLevelNameEn(config.getLevelNameEn());
                response.setHasExclusiveService(config.getHasExclusiveService());
                response.setHasBadge(config.getHasBadge());
                response.setHasAnnualEvent(config.getHasAnnualEvent());
                response.setHasRwaQualification(config.getHasRwaQualification());
                response.setHasVipSeat(config.getHasVipSeat());
                list.add(response);
            }

            log.info("获取所有等级其他权益成功，数量: {}", list.size());
            return list;
        } catch (Exception e) {
            log.error("获取所有等级其他权益失败: {}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    @Override
    public Map<String, Object> validatePromotion(Long driverId, Integer targetLevel) {
        Map<String, Object> result = new HashMap<>();
        try {
            // 获取司机当前信息
            DriverUser driver = driverUserService.getById(driverId);
            if (driver == null) {
                result.put("success", false);
                result.put("message", "司机不存在");
                return result;
            }

            Integer currentLevel = driver.getLevel();
            // 如果当前等级为空或0，默认为1级（新用户）
            if (currentLevel == null || currentLevel == 0) {
                currentLevel = 1;
            }
            result.put("currentLevel", currentLevel);
            result.put("targetLevel", targetLevel);

            log.info("晋升校验: driverId={}, currentLevel={}, targetLevel={}", driverId, currentLevel, targetLevel);

            // 验证目标等级是否合理
            if (targetLevel == null || targetLevel < 1 || targetLevel > 5) {
                result.put("success", false);
                result.put("message", "目标等级无效，应为1-5");
                return result;
            }

            // 目标等级不能超过当前等级+1
            if (targetLevel > currentLevel + 1) {
                log.warn("晋升等级校验失败: driverId={}, currentLevel={}, targetLevel={}, 原因: 目标等级不能超过当前等级+1",
                        driverId, currentLevel, targetLevel);
                result.put("success", false);
                result.put("message", "目标等级不能超过当前等级+1");
                return result;
            }

            // 获取目标等级配置
            DriverLevelConfig targetConfig = driverLevelConfigService.getByLevel(targetLevel);
            if (targetConfig == null) {
                result.put("success", false);
                result.put("message", "目标等级配置不存在");
                return result;
            }

            // 获取累计数据
            DriverCumulativeData cumulativeData = cumulativeDataService.getByDriverId(driverId);

            // 获取质素评分历史记录（用于计算平均分和月均出勤班数，包含当月）
            List<DriverQualityScoreSummary> qualitySummaryList = qualityScoreSummaryService.listByDriverId(driverId);
            String currentMonth = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
            if (qualitySummaryList != null) {
                // 过滤掉scoreMonth为空或未来的月份（当月之后的月份不计算）
                final String finalCurrentMonth = currentMonth;
                qualitySummaryList = qualitySummaryList.stream()
                        .filter(s -> s.getScoreMonth() != null && s.getScoreMonth().compareTo(finalCurrentMonth) <= 0)
                        .collect(Collectors.toList());
            }

            // 验证各条件
            boolean mileagePass = false;
            boolean posPass = false;
            boolean qualityScorePass = false;
            boolean shiftsPass = false;

            // 从订单表获取累计数据（与getPromotionProgress保持一致）
            Map<String, Object> orderStats = orderService.getCumulativeStatsFromOrders(driverId);
            BigDecimal totalMileage = orderStats != null && orderStats.get("totalMileage") != null
                    ? (BigDecimal) orderStats.get("totalMileage") : BigDecimal.ZERO;
            BigDecimal totalPos = orderStats != null && orderStats.get("totalPosAmount") != null
                    ? (BigDecimal) orderStats.get("totalPosAmount") : BigDecimal.ZERO;

            // 累计里程检查
            Integer requiredMileage = targetConfig.getCumulativeMileage();
            mileagePass = totalMileage.compareTo(new BigDecimal(requiredMileage)) >= 0;
            result.put("totalMileage", totalMileage);
            result.put("requiredMileage", requiredMileage);
            result.put("mileagePass", mileagePass);

            // 累计POS检查
            BigDecimal requiredPos = targetConfig.getCumulativePosAmount();
            posPass = totalPos.compareTo(requiredPos) >= 0;
            result.put("totalPos", totalPos);
            result.put("requiredPos", requiredPos);
            result.put("posPass", posPass);

            // 质素评分检查（从汇总表获取历史所有记录的平均分）
            Integer qualityScore = 0;
            if (qualitySummaryList != null && !qualitySummaryList.isEmpty()) {
                BigDecimal totalScore = BigDecimal.ZERO;
                int count = 0;
                for (DriverQualityScoreSummary summary : qualitySummaryList) {
                    if (summary.getTotalQualityScore() != null) {
                        totalScore = totalScore.add(summary.getTotalQualityScore());
                        count++;
                    }
                }
                if (count > 0) {
                    qualityScore = totalScore.divide(BigDecimal.valueOf(count), 0, BigDecimal.ROUND_HALF_UP).intValue();
                }
            }
            Integer requiredQualityScore = targetConfig.getMinQualityScore();
            qualityScorePass = qualityScore >= requiredQualityScore;
            result.put("qualityScore", qualityScore);
            result.put("requiredQualityScore", requiredQualityScore);
            result.put("qualityScorePass", qualityScorePass);

            // 出勤班数检查（累计所有已结单订单数 / 有记录的总月数 = 月均出勤班数）
            int totalShifts = orderService.countCompletedOrdersByDriverId(driverId);
            // 按月份去重计算月份数，而不是按记录数
            int monthCount = 0;
            if (qualitySummaryList != null && !qualitySummaryList.isEmpty()) {
                monthCount = qualitySummaryList.stream()
                        .map(DriverQualityScoreSummary::getScoreMonth)
                        .filter(Objects::nonNull)
                        .distinct()
                        .collect(Collectors.toList()).size();
            }
            // 如果没有历史记录，但有出勤天数，则当月算1个月
            if (monthCount == 0 && totalShifts > 0) {
                monthCount = 1;
            }
            int shifts = monthCount > 0 ? totalShifts / monthCount : 0;
            Integer requiredShifts = targetConfig.getMinMonthlyShifts();
            shiftsPass = shifts >= requiredShifts;
            result.put("shifts", shifts);
            result.put("requiredShifts", requiredShifts);
            result.put("shiftsPass", shiftsPass);

            // 综合判断
            boolean allPass = mileagePass && posPass && qualityScorePass && shiftsPass;
            result.put("success", allPass);
            result.put("message", allPass ? "满足晋升条件" : "不满足晋升条件");

            // 打印详细日志
            log.info("验证晋升条件 driverId:{}, targetLevel:{}, currentLevel:{}, 结果:{}, " +
                    "里程:{}/{}, POS:{}/{}, 质素评分:{}/{}, 出勤:{}/{}",
                    driverId, targetLevel, currentLevel, allPass,
                    totalMileage, requiredMileage, totalPos, requiredPos,
                    qualityScore, requiredQualityScore, shifts, requiredShifts);
            return result;

        } catch (Exception e) {
            log.error("验证晋升条件失败 driverId:{}, targetLevel:{}, error:{}", driverId, targetLevel, e.getMessage(), e);
            result.put("success", false);
            result.put("message", "验证失败: " + e.getMessage());
            return result;
        }
    }

    @Override
    public DriverLevelPromotionProgressResponse getPromotionProgress(Long driverId, Integer targetLevel) {
        DriverLevelPromotionProgressResponse response = new DriverLevelPromotionProgressResponse();
        try {
            // 获取司机当前信息
            DriverUser driver = driverUserService.getById(driverId);
            if (driver == null) {
                response.setMessage("司机不存在");
                return response;
            }

            Integer currentLevel = driver.getLevel();
            response.setCurrentLevel(currentLevel);

            // 获取目标等级配置
            DriverLevelConfig targetConfig = driverLevelConfigService.getByLevel(targetLevel);
            if (targetConfig == null) {
                response.setMessage("目标等级配置不存在");
                return response;
            }

            response.setTargetLevel(targetLevel);
            response.setCurrentLevelName(driverLevelConfigService.getByLevel(currentLevel).getLevelName());
            response.setTargetLevelName(targetConfig.getLevelName());

            // 从订单获取累计数据
            Map<String, Object> orderStats = orderService.getCumulativeStatsFromOrders(driverId);
            BigDecimal totalMileage = orderStats != null && orderStats.get("totalMileage") != null
                    ? (BigDecimal) orderStats.get("totalMileage") : BigDecimal.ZERO;
            BigDecimal totalPosAmount = orderStats != null && orderStats.get("totalPosAmount") != null
                    ? (BigDecimal) orderStats.get("totalPosAmount") : BigDecimal.ZERO;

            // 获取质素评分历史记录（用于计算平均分和月均出勤班数，包含当月）
            List<DriverQualityScoreSummary> qualitySummaryList = qualityScoreSummaryService.listByDriverId(driverId);
            String currentMonth = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
            if (qualitySummaryList != null) {
                // 过滤掉scoreMonth为空或未来的月份（当月之后的月份不计算）
                final String finalCurrentMonth = currentMonth;
                qualitySummaryList = qualitySummaryList.stream()
                        .filter(s -> s.getScoreMonth() != null && s.getScoreMonth().compareTo(finalCurrentMonth) <= 0)
                        .collect(Collectors.toList());
            }

            // 累计里程
            Integer requiredMileage = targetConfig.getCumulativeMileage();
            response.setTotalMileage(totalMileage);
            response.setRequiredMileage(requiredMileage);
            response.setMileagePass(totalMileage.compareTo(new BigDecimal(requiredMileage)) >= 0);

            // 累计POS
            BigDecimal requiredPosAmount = targetConfig.getCumulativePosAmount();
            response.setTotalPosAmount(totalPosAmount);
            response.setRequiredPosAmount(requiredPosAmount);
            response.setPosPass(totalPosAmount.compareTo(requiredPosAmount) >= 0);

            // 质素评分（从汇总表获取历史所有记录的平均分）
            Integer qualityScore = 0;
            if (qualitySummaryList != null && !qualitySummaryList.isEmpty()) {
                BigDecimal totalScore = BigDecimal.ZERO;
                int count = 0;
                for (DriverQualityScoreSummary summary : qualitySummaryList) {
                    if (summary.getTotalQualityScore() != null) {
                        totalScore = totalScore.add(summary.getTotalQualityScore());
                        count++;
                    }
                }
                if (count > 0) {
                    qualityScore = totalScore.divide(BigDecimal.valueOf(count), 0, BigDecimal.ROUND_HALF_UP).intValue();
                }
            }
            Integer requiredQualityScore = targetConfig.getMinQualityScore();
            response.setQualityScore(qualityScore);
            response.setRequiredQualityScore(requiredQualityScore);
            response.setQualityScorePass(qualityScore >= requiredQualityScore);

            // 出勤班数（累计所有已结单订单数 / 有记录的总月数 = 月均出勤班数）
            int totalShifts = orderService.countCompletedOrdersByDriverId(driverId);
            int monthCount = qualitySummaryList != null ? qualitySummaryList.size() : 0;
            // 如果没有历史记录，但有出勤天数，则当月算1个月
            if (monthCount == 0 && totalShifts > 0) {
                monthCount = 1;
            }
            int monthlyShifts = monthCount > 0 ? totalShifts / monthCount : 0;
            Integer requiredMonthlyShifts = targetConfig.getMinMonthlyShifts();
            response.setMonthlyShifts(monthlyShifts);
            response.setRequiredMonthlyShifts(requiredMonthlyShifts);
            response.setShiftsPass(monthlyShifts >= requiredMonthlyShifts);

            // 综合判断
            boolean canPromote = response.getMileagePass() && response.getPosPass()
                    && response.getQualityScorePass() && response.getShiftsPass();
            response.setCanPromote(canPromote);
            response.setMessage(canPromote ? "满足晋升条件" : "不满足晋升条件");

            log.info("获取晋升进度 driverId:{}, targetLevel:{}, canPromote:{}", driverId, targetLevel, canPromote);
            return response;

        } catch (Exception e) {
            log.error("获取晋升进度失败 driverId:{}, targetLevel:{}, error:{}", driverId, targetLevel, e.getMessage(), e);
            response.setMessage("获取晋升进度失败: " + e.getMessage());
            return response;
        }
    }

    /**
     * 执行降级操作
     * 逻辑简单：直接更新等级即可，不需要校验复杂的累计数据
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean downgradeLevel(Long driverId, Integer targetLevel) {
        // 1. 基础校验
        if (targetLevel == null || targetLevel < 1 || targetLevel > 5) {
            log.warn("降级目标等级无效: {}", targetLevel);
            return false;
        }

        DriverUser driver = driverUserService.getById(driverId);
        if (driver == null) {
            log.warn("司机不存在: {}", driverId);
            return false;
        }

        Integer currentLevel = driver.getLevel();
        if (currentLevel == null) currentLevel = 1;

        // 2. 可选：防止误操作，如果目标等级比当前等级还高，则拦截
        if (targetLevel > currentLevel) {
            log.warn("降级目标等级不能高于当前等级: current={}, target={}", currentLevel, targetLevel);
            return false;
        }

        // 3. 如果等级没变，直接返回成功
        if (targetLevel.equals(currentLevel)) {
            return true;
        }

        // 4. 执行更新
        driver.setLevel(targetLevel);
        // 可以在这里添加降级相关的其他逻辑，比如发送通知、记录日志等

        return driverUserService.updateById(driver);
    }

}
