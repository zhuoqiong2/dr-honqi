package com.dr.driver.service.service.impl;

import com.dr.driver.common.common.config.AppJwtConfig;
import com.dr.driver.common.common.constant.BusinessConstant;
import com.dr.driver.common.common.constant.RedisKeyConstant;
import com.dr.driver.common.common.dto.request.app.AppRegisterRequest;
import com.dr.driver.common.common.dto.response.app.AppLoginResponse;
import com.dr.driver.common.common.enums.AccountStatusEnum;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.common.common.exception.BusinessException;
import com.dr.driver.common.common.util.*;
import io.jsonwebtoken.Claims;
import com.dr.driver.service.entity.DriverLevelConfig;
import com.dr.driver.service.service.DriverLevelConfigService;
import java.math.BigDecimal;
import com.dr.driver.service.entity.DriverUser;

import com.dr.driver.service.service.DriverUserService;
import com.dr.driver.service.service.AppAuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Qualifier;

import javax.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;

@Slf4j
@Service
@Profile("!admin")
@RequiredArgsConstructor
public class AppAuthServiceImpl implements AppAuthService {

    private final DriverUserService driverLoginService;

    @Qualifier("appRedisTemplate")
    private final RedisTemplate<String, Object> redisTemplate;

    private final SmsUtil smsUtil;

    private final AppJwtConfig jwtConfig;

    private final RateLimiterUtil rateLimiterUtil;

    private final DriverLevelConfigService levelConfigService;




    @Override
    @Transactional
    public void register(AppRegisterRequest request) {
        // 验证手机号和密码
        ValidationUtil.validatePhone(request.getPhone());
        ValidationUtil.validatePassword(request.getPassword());

        // 验证验证码（key包含countryCode）
        String countryCode = request.getCountryCode();
        String fullPhoneForKey = (countryCode != null ? countryCode : "") + request.getPhone();
        String redisKey = String.format(
                RedisKeyConstant.SMS_CODE_KEY,
                fullPhoneForKey,
                BusinessConstant.SMS_TYPE_REGISTER
        );
        String storedCode = (String) redisTemplate.opsForValue().get(redisKey);
        if (storedCode == null || !storedCode.equals(request.getSmsCode())) {
            // 增加错误次数
            increaseErrorCount(fullPhoneForKey, BusinessConstant.SMS_TYPE_REGISTER);
            throw new BusinessException(ResultCodeEnum.SMS_CODE_ERROR);
        }

        // 检查用户名/手机号是否已存在
        if (driverLoginService.existsUsername(request.getUsername())) {
            throw new BusinessException(ResultCodeEnum.USERNAME_EXIST);
        }
        if (driverLoginService.existsPhone(request.getPhone())) {
            throw new BusinessException(ResultCodeEnum.PHONE_EXIST);
        }

        // 保存用户信息
        DriverUser driver = new DriverUser();
        driver.setUsername(request.getUsername());
        String salt = PasswordEncoderUtil.generateSalt();
        driver.setSalt(salt);
        driver.setNickName(request.getNickName());
        driver.setPassword(PasswordEncoderUtil.encode(request.getPassword(), salt));
        driver.setPhone(request.getPhone());
        driver.setEmail(request.getEmail());
        driver.setRealName(request.getRealName());
        driver.setCountryCode(request.getCountryCode());
        driver.setAccountStatus(AccountStatusEnum.NORMAL.getCode()); // 默认正常状态
        driver.setLoginStatus(1); // 默认正常状态
        driver.setLevel(1); // 默认等级1级
        driver.setCreateTime(LocalDateTime.now());
        driver.setUpdateTime(LocalDateTime.now());


        driverLoginService.save(driver);

        // 删除验证码
        redisTemplate.delete(redisKey);

        // 验证成功后清除错误计数
        clearErrorCount(fullPhoneForKey, BusinessConstant.SMS_TYPE_REGISTER);
    }

    @Override
    public AppLoginResponse loginByPassword(String account, String password,HttpServletRequest servletRequest) {
        // 获取客户端IP
        String ip = IpUtil.getClientIp(servletRequest);
        // 限流：IP维度 1分钟最多10次登录尝试（key格式：login:ip:127.0.0.1）
        rateLimiterUtil.checkByIp(ip, 5, 60);

        DriverUser user;
        // 优先按用户名查询
        user = driverLoginService.lambdaQuery()
                .eq(DriverUser::getUsername, account)
                .one();
        // 如果用户名没找到，再按手机号查询
        if (user == null) {
            user = driverLoginService.lambdaQuery()
                    .eq(DriverUser::getPhone, account)
                    .one();
        }
        // 如果还没找到，判断账号是否为大中华区手机号，再查一次（兼容老逻辑）
        if (user == null && PhoneRegexUtil.validateGreaterChina(account)) {
            user = driverLoginService.lambdaQuery()
                    .eq(DriverUser::getPhone, account)
                    .one();
        }
        if (user == null) {
            throw new BusinessException(ResultCodeEnum.USER_NOT_FOUND);
        }

        // 验证账号状态
        if (user.getAccountStatus() != AccountStatusEnum.NORMAL.getCode()) {
            throw new BusinessException(ResultCodeEnum.ACCOUNT_FORBIDDEN);
        }

        // 验证账号是否被禁用
        if (user.getAccountStatus() != 1) {
            throw new BusinessException(ResultCodeEnum.ACCOUNT_FORBIDDEN);
        }

        // 验证密码
        if (user.getSalt() == null || user.getPassword() == null) {
            throw new BusinessException(ResultCodeEnum.PASSWORD_ERROR);
        }
        if (!PasswordEncoderUtil.matches(password, user.getSalt(), user.getPassword())) {
            throw new BusinessException(ResultCodeEnum.PASSWORD_ERROR);
        }

        // 生成登录响应（要在更新lastLoginTime之前，获取首次登录状态）
        AppLoginResponse response = buildLoginResponse(user);

        // 更新最后登录时间
        user.setLastLoginTime(LocalDateTime.now());
        driverLoginService.updateById(user);

        // 返回登录响应
        return response;
    }

    @Override
    public AppLoginResponse loginBySmsCode(String countryCode, String phone, String code) {
        // 验证手机号
        ValidationUtil.validatePhone(phone);

        // 验证验证码（key包含countryCode）
        String fullPhoneForKey = countryCode + phone;
        String redisKey = String.format(
                RedisKeyConstant.SMS_CODE_KEY,
                fullPhoneForKey,
                BusinessConstant.SMS_TYPE_LOGIN
        );
        String storedCode = (String) redisTemplate.opsForValue().get(redisKey);
        if (storedCode == null || !storedCode.equals(code)) {
            // 增加错误次数
            increaseErrorCount(fullPhoneForKey, BusinessConstant.SMS_TYPE_LOGIN);
            throw new BusinessException(ResultCodeEnum.SMS_CODE_ERROR);
        }

        // 查询用户
        DriverUser driver = driverLoginService.getByPhone(phone);
        if (driver == null) {
            throw new BusinessException(ResultCodeEnum.USER_NOT_FOUND);
        }

        // 验证账号状态
        if (driver.getAccountStatus() != AccountStatusEnum.NORMAL.getCode()) {
            throw new BusinessException(ResultCodeEnum.ACCOUNT_FORBIDDEN);
        }

        // 验证账号是否被禁用
        if (driver.getAccountStatus() != 1) {
            throw new BusinessException(ResultCodeEnum.ACCOUNT_FORBIDDEN);
        }

        // 生成登录响应（要在更新lastLoginTime之前，获取首次登录状态）
        AppLoginResponse response = buildLoginResponse(driver);

        // 更新最后登录时间
        driver.setLastLoginTime(LocalDateTime.now());
        driverLoginService.updateById(driver);

        // 删除验证码
        redisTemplate.delete(redisKey);

        // 验证成功后清除错误计数
        clearErrorCount(fullPhoneForKey, BusinessConstant.SMS_TYPE_LOGIN);

        // 返回登录响应
        return response;
    }

    @Override
    @Transactional
    public void resetPassword(String countryCode, String phone, String code, String newPassword) {
        // 验证手机号和新密码
        ValidationUtil.validatePhone(phone);
        ValidationUtil.validatePassword(newPassword);

        // 验证验证码（key包含countryCode）
        String fullPhoneForKey = countryCode + phone;
        String redisKey = String.format(
                RedisKeyConstant.SMS_CODE_KEY,
                fullPhoneForKey,
                BusinessConstant.SMS_TYPE_RESET_PWD
        );
        String storedCode = (String) redisTemplate.opsForValue().get(redisKey);
        if (storedCode == null || !storedCode.equals(code)) {
            // 增加错误次数
            increaseErrorCount(fullPhoneForKey, BusinessConstant.SMS_TYPE_RESET_PWD);
            throw new BusinessException(ResultCodeEnum.SMS_CODE_ERROR);
        }

        // 验证成功后清除错误计数
        clearErrorCount(fullPhoneForKey, BusinessConstant.SMS_TYPE_RESET_PWD);

        // 查询用户
        DriverUser driver = driverLoginService.getByPhone(phone);
        if (driver == null) {
            throw new BusinessException(ResultCodeEnum.USER_NOT_FOUND);
        }

        // 更新密码
        String newSalt = PasswordEncoderUtil.generateSalt();
        driver.setSalt(newSalt);
        driver.setPassword(PasswordEncoderUtil.encode(newPassword, newSalt));
        driver.setUpdateTime(LocalDateTime.now());
        driverLoginService.updateById(driver);

        // 删除验证码
        redisTemplate.delete(redisKey);
    }

    /**
     * 构建登录响应
     * @param driver 用户信息
     * @return 登录响应
     */
    private AppLoginResponse buildLoginResponse(DriverUser driver) {
        AppLoginResponse response = new AppLoginResponse();

        // 获取用户级别信息，添加空值检查
        Integer level = driver.getLevel();
        if (level == null) {
            level = 1; // 默认等级1级
            // 同时更新用户的等级为默认值
            driver.setLevel(level);
            driverLoginService.updateById(driver);
        }
        
        DriverLevelConfig levelConfig = levelConfigService.getByLevel(level);
        if (levelConfig != null) {
            response.setLevelName(levelConfig.getLevelName());
        } else {
            response.setLevelName("普通会员"); // 默认级别名称
        }
        
        response.setUserId(driver.getId());
        response.setUsername(driver.getUsername());
        response.setRealName(driver.getRealName());
        response.setEmail(driver.getEmail());
        response.setAvatar(driver.getAvatar());
        response.setPhone(driver.getPhone());
        response.setLevel(level);
        response.setNickName(driver.getNickName());
        response.setPointsTotal(driver.getPointsTotal() != null ? driver.getPointsTotal() : 0);
        response.setCurrentPointsTotal(driver.getCurrentPointsTotal() != null ? driver.getCurrentPointsTotal() : 0);
        response.setUsePointsTotal(driver.getUsePointsTotal() != null ? driver.getUsePointsTotal() : 0);
        response.setRwbBalance(driver.getRwbBalance() != null ? driver.getRwbBalance() : BigDecimal.ZERO);
        response.setWalletAmountTotal(driver.getWalletAmountTotal() != null ? driver.getWalletAmountTotal() : BigDecimal.ZERO);
        response.setScoreRatingTotal(driver.getScoreRatingTotal() != null ? driver.getScoreRatingTotal() : BigDecimal.ZERO);
        response.setMileageTotal(driver.getMileageTotal() != null ? driver.getMileageTotal() : BigDecimal.ZERO);
        response.setPosAmountTotal(driver.getPosAmountTotal() != null ? driver.getPosAmountTotal() : BigDecimal.ZERO);
        response.setCarRentalCount(driver.getCarRentalCount() != null ? driver.getCarRentalCount() : 0);
        response.setFaceVerified(driver.getFaceVerified() != null ? driver.getFaceVerified() : 0);

        // 判断是否首次登录（lastLoginTime为NULL表示首次登录）
        response.setFirstLogin(driver.getLastLoginTime() == null ? 1 : 0);

        // 生成token
        String token = jwtConfig.createToken(driver.getId(), driver.getUsername());
        response.setToken(token);

        // 生成refreshToken
        String refreshToken = jwtConfig.createRefreshToken(driver.getId(), driver.getUsername());
        response.setRefreshToken(refreshToken);

        // 存储accessToken到Redis，实现单点登录（新登录会覆盖旧token）
        String redisKey = String.format(RedisKeyConstant.APP_USER_TOKEN_KEY, driver.getId());
        redisTemplate.opsForValue().set(redisKey, token, jwtConfig.getAccessTokenExpireTime(), java.util.concurrent.TimeUnit.MILLISECONDS);

        // 单独存储refreshToken
        String refreshTokenKey = String.format(RedisKeyConstant.APP_USER_REFRESH_TOKEN_KEY, driver.getId());
        redisTemplate.opsForValue().set(refreshTokenKey, refreshToken, jwtConfig.getRefreshTokenExpireTime(), java.util.concurrent.TimeUnit.MILLISECONDS);

        log.info("Token存储成功: 键={}, 值={}, refreshToken键={}", redisKey, token, refreshTokenKey);

        return response;
    }

    @Override
    public void logout(Long userId) {
        // 清除Redis中的accessToken和refreshToken
        String redisKey = String.format(RedisKeyConstant.APP_USER_TOKEN_KEY, userId);
        String refreshTokenKey = String.format(RedisKeyConstant.APP_USER_REFRESH_TOKEN_KEY, userId);
        Boolean deleted = redisTemplate.delete(redisKey);
        Boolean refreshDeleted = redisTemplate.delete(refreshTokenKey);
        log.info("用户登出，清除token - userId: {}, accessToken结果: {}, refreshToken结果: {}", userId, deleted, refreshDeleted);
    }

    @Override
    public void cancelAccount(Long userId) {
        // 清除Redis中的token
        String redisKey = String.format(RedisKeyConstant.APP_USER_TOKEN_KEY, userId);
        redisTemplate.delete(redisKey);
        // 设置账号为已注销状态
        driverLoginService.cancelAccount(userId);
        log.info("用户 {} 账号已注销", userId);
    }

    @Override
    public void changePassword(Long userId, String currentPassword, String newPassword) {
        // 验证新密码格式
        ValidationUtil.validatePassword(newPassword);

        // 查询用户
        DriverUser driver = driverLoginService.getById(userId);
        if (driver == null) {
            throw new BusinessException(ResultCodeEnum.USER_NOT_FOUND);
        }

        // 验证当前密码
        String currentEncryptedPassword = PasswordEncoderUtil.encode(currentPassword, driver.getSalt());
        if (!currentEncryptedPassword.equals(driver.getPassword())) {
            throw new BusinessException(ResultCodeEnum.PASSWORD_ERROR);
        }

        // 更新密码
        String newSalt = PasswordEncoderUtil.generateSalt();
        driver.setSalt(newSalt);
        driver.setPassword(PasswordEncoderUtil.encode(newPassword, newSalt));
        driver.setUpdateTime(LocalDateTime.now());
        driverLoginService.updateById(driver);

        // 清除Redis中的token，强制重新登录
        String redisKey = String.format(RedisKeyConstant.APP_USER_TOKEN_KEY, userId);
        redisTemplate.delete(redisKey);
        log.info("用户 {} 修改密码成功，已清除token", userId);
    }

    @Override
    public AppLoginResponse refreshToken(String refreshToken) {
        if (refreshToken == null || refreshToken.isEmpty()) {
            throw new BusinessException(ResultCodeEnum.TOKEN_INVALID);
        }

        // 验证refreshToken是否有效
        Claims claims;
        try {
            claims = jwtConfig.getClaims(refreshToken);
        } catch (Exception e) {
            log.warn("refreshToken解析失败: {}", e.getMessage());
            throw new BusinessException(ResultCodeEnum.TOKEN_INVALID);
        }

        // 检查是否过期
        if (jwtConfig.isExpired(refreshToken)) {
            log.warn("refreshToken已过期");
            throw new BusinessException(ResultCodeEnum.TOKEN_INVALID);
        }

        // 获取用户信息
        Long userId = Long.valueOf(claims.getSubject());

        // 检查Redis中的refreshToken是否存在（判断是否被顶替或已退出）
        String refreshTokenKey = String.format(RedisKeyConstant.APP_USER_REFRESH_TOKEN_KEY, userId);
        Object storedRefreshToken = redisTemplate.opsForValue().get(refreshTokenKey);
        if (storedRefreshToken == null) {
            // Redis中无refreshToken，说明被其他设备顶替或已手动退出
            log.warn("用户 {} 的refreshToken已失效，可能在其他设备登录或已退出", userId);
            throw new BusinessException(ResultCodeEnum.TOKEN_REPLACED);
        }

        // 检查传入的refreshToken是否与存储的匹配
        if (!refreshToken.equals(storedRefreshToken.toString())) {
            log.warn("用户 {} 的refreshToken不匹配，可能在其他设备登录", userId);
            throw new BusinessException(ResultCodeEnum.TOKEN_REPLACED);
        }

        DriverUser driver = driverLoginService.getById(userId);
        if (driver == null) {
            throw new BusinessException(ResultCodeEnum.USER_NOT_FOUND);
        }

        // 验证账号状态
        if (driver.getAccountStatus() != AccountStatusEnum.NORMAL.getCode()) {
            throw new BusinessException(ResultCodeEnum.ACCOUNT_FORBIDDEN);
        }

        // 生成新的token
        return buildLoginResponse(driver);
    }

    /**
     * 增加验证码错误次数
     */
    private void increaseErrorCount(String phone, String type) {
        try {
            String errorCountKey = String.format(RedisKeyConstant.SMS_ERROR_COUNT_KEY, phone, type);
            Long count = redisTemplate.opsForValue().increment(errorCountKey);
            if (count != null && count == 1) {
                // 首次错误，设置过期时间
                redisTemplate.expire(errorCountKey, BusinessConstant.SMS_ERROR_LOCK_MINUTES, java.util.concurrent.TimeUnit.MINUTES);
            }
            log.warn("验证码错误次数增加: phone={}, type={}, count={}", phone, type, count);
        } catch (Exception e) {
            log.error("增加错误次数失败: phone={}, type={}", phone, type, e);
        }
    }

    /**
     * 清除验证码错误次数
     */
    private void clearErrorCount(String phone, String type) {
        try {
            String errorCountKey = String.format(RedisKeyConstant.SMS_ERROR_COUNT_KEY, phone, type);
            redisTemplate.delete(errorCountKey);
            log.info("验证码错误次数已清除: phone={}, type={}", phone, type);
        } catch (Exception e) {
            log.error("清除错误次数失败: phone={}, type={}", phone, type, e);
        }
    }
}
