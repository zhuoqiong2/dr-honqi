package com.dr.driver.service.service;

import com.dr.driver.service.entity.DriverUser;
import com.baomidou.mybatisplus.extension.service.IService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 司机信息表 服务类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-13
 */
public interface DriverUserService extends IService<DriverUser> {

    boolean existsUsername(String username);

    boolean existsPhone(String phone);

    DriverUser getByPhone(String phone);

    boolean cancelAccount(Long userId);

    /**
     * 根据用户名查询司机
     * @param username 用户名
     * @return 司机信息
     */
    DriverUser getByUsername(String username);

    List<DriverUser> getUserAccountStatusList();

    /**
     * 增加RWB到用户余额
     * @param driverId 司机ID
     * @param rwbAmount 增加数量（正数）
     * @param transactionType 变动类型
     * @param transactionDate 变动日期
     * @param remark 备注
     * @return 是否成功
     */
    boolean additionRwbToUserBalance(Long driverId, BigDecimal rwbAmount, Integer transactionType, String transactionDate, String remark);

    /**
     * 从用户余额扣减RWB
     * @param driverId 司机ID
     * @param rwbAmount 扣减数量（正数）
     * @param transactionType 变动类型
     * @param transactionDate 变动日期
     * @param remark 备注
     * @return 是否成功（RWB余额不足返回false）
     */
    boolean subtractionRwbToUserBalance(Long driverId, BigDecimal rwbAmount, Integer transactionType, String transactionDate, String remark);

    /**
     * 批量统计新增司机数量
     * @param todayStart 今日开始时间
     * @param todayEnd 今日结束时间
     * @param yesterdayStart 昨日开始时间
     * @param yesterdayEnd 昨日结束时间
     * @param dayBeforeYesterdayStart 前天开始时间
     * @param dayBeforeYesterdayEnd 前天结束时间
     * @param firstDayOfMonthStart 本月第一天开始时间
     * @param firstDayOfMonthEnd 本月第一天结束时间
     * @return 统计结果
     */
    Map<String, Long> countNewDriversByDateRanges(LocalDateTime todayStart, LocalDateTime todayEnd,
                                                  LocalDateTime yesterdayStart, LocalDateTime yesterdayEnd,
                                                  LocalDateTime dayBeforeYesterdayStart, LocalDateTime dayBeforeYesterdayEnd,
                                                  LocalDateTime firstDayOfMonthStart, LocalDateTime firstDayOfMonthEnd);
}
