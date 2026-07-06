package com.dr.driver.service.service.impl;

import com.dr.driver.common.common.constant.RedissonDistributedConstant;
import com.dr.driver.common.common.enums.RwbTransactionTypeEnum;
import com.dr.driver.common.common.util.RedissonLuaDistributedLockUtil;
import com.dr.driver.service.entity.DriverFreeDayConfig;
import com.dr.driver.service.entity.DriverFreeDayPurchase;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.mapper.DriverFreeDayConfigMapper;
import com.dr.driver.service.mapper.DriverFreeDayPurchaseMapper;
import com.dr.driver.service.service.DriverFreeDayService;
import com.dr.driver.service.service.DriverUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 免租兑换Service实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverFreeDayServiceImpl implements DriverFreeDayService {

    private final DriverFreeDayConfigMapper driverFreeDayConfigMapper;
    private final DriverFreeDayPurchaseMapper driverFreeDayPurchaseMapper;
    private final DriverUserService driverUserService;
    private final RedissonLuaDistributedLockUtil redissonLockUtil;

    @Override
    public List<DriverFreeDayConfig> getActiveConfigs() {
        return driverFreeDayConfigMapper.selectActiveList();
    }

    @Override
    public DriverFreeDayConfig getConfigByLevel(Integer dayLevel) {
        return driverFreeDayConfigMapper.selectByLevel(dayLevel);
    }

    @Override
    public DriverFreeDayConfig getConfigById(Long id) {
        return driverFreeDayConfigMapper.selectById(id);
    }

    @Override
    public List<DriverFreeDayPurchase> getPurchasesByDriverIdAndMonth(Long driverId, String purchaseMonth) {
        return driverFreeDayPurchaseMapper.selectByDriverIdAndMonth(driverId, purchaseMonth);
    }

    @Override
    public boolean hasPurchased(Long driverId, String purchaseMonth, Integer dayLevel) {
        DriverFreeDayPurchase purchase = driverFreeDayPurchaseMapper.selectByDriverIdAndMonthAndLevel(driverId, purchaseMonth, dayLevel);
        return purchase != null;
    }

    @Override
    public Integer getAvailableDays(Long driverId) {
        return driverFreeDayPurchaseMapper.countAvailableByDriverId(driverId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void purchaseFreeDay(Long driverId, Integer dayLevel) {
        // 获取配置
        DriverFreeDayConfig config = driverFreeDayConfigMapper.selectByLevel(dayLevel);
        if (config == null) {
            throw new RuntimeException("商品不存在或已下架");
        }

        String currentMonth = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));

        // 分布式锁（防止并发购买）
        String lockKey = String.format(RedissonDistributedConstant.DRIVER_FREE_DAY_BUY_LOCK_KEY, driverId, dayLevel);
        RLock lock = null;
        try {
            lock = redissonLockUtil.tryLock(lockKey, 5, 30, TimeUnit.SECONDS);
            if (lock == null) {
                throw new RuntimeException("系统繁忙，请稍后重试");
            }

            // 再次检查配置是否存在
            config = driverFreeDayConfigMapper.selectByLevel(dayLevel);
            if (config == null) {
                throw new RuntimeException("商品不存在或已下架");
            }

            // 检查是否已购买
            if (hasPurchased(driverId, currentMonth, dayLevel)) {
                throw new RuntimeException("该商品本月已购买");
            }

            // 检查RWB余额是否足够
            BigDecimal rwbAmount = config.getRwbAmount();
            DriverUser driverUser = driverUserService.getById(driverId);
            if (driverUser == null) {
                throw new RuntimeException("用户不存在");
            }

            BigDecimal rwbBalance = driverUser.getRwbBalance();
            if (rwbBalance == null) {
                rwbBalance = BigDecimal.ZERO;
            }
            if (rwbBalance.compareTo(rwbAmount) < 0) {
                throw new RuntimeException("RWB余额不足，需要" + rwbAmount.intValue() + "RWB");
            }

            // 扣减RWB余额
            boolean consumeResult = driverUserService.subtractionRwbToUserBalance(
                    driverId, rwbAmount, RwbTransactionTypeEnum.BUY_FREE_DAY.getCode(), LocalDate.now().toString(), RwbTransactionTypeEnum.BUY_FREE_DAY.getMessage());
            if (!consumeResult) {
                throw new RuntimeException("RWB扣减失败");
            }

            // 创建购买记录
            DriverFreeDayPurchase purchase = new DriverFreeDayPurchase();
            purchase.setDriverId(driverId);
            purchase.setDayLevel(dayLevel);
            purchase.setRwbAmount(rwbAmount);
            purchase.setPurchaseMonth(currentMonth);
            purchase.setStatus(0);
            purchase.setCreateTime(LocalDateTime.now());
            purchase.setUpdateTime(LocalDateTime.now());
            driverFreeDayPurchaseMapper.insert(purchase);

            log.info("用户 {} 购买免租成功，dayLevel: {}, 消耗RWB: {}, 获得免租天数: {}天", driverId, dayLevel, rwbAmount, config.getFreeDays());

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            log.error("购买免租异常，driverId: {}, dayLevel: {}", driverId, dayLevel, e);
            throw new RuntimeException("系统异常: " + e.getMessage());
        } finally {
            if (lock != null && lock.isHeldByCurrentThread()) {
                redissonLockUtil.unlock(lock);
            }
        }
    }
}