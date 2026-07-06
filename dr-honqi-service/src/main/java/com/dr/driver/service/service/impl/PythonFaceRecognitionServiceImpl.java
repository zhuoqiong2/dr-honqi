package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dr.driver.common.common.context.AppUserContext;
import com.dr.driver.common.common.dto.response.ViewFileResponse;
import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.common.common.config.AppJwtConfig;
import com.dr.driver.common.common.util.RetryUtil;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.service.DriverUserService;
import com.dr.driver.service.service.FaceRecognitionService;
import com.dr.driver.service.service.UploadService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.http.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.multipart.MultipartFile;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.annotation.PostConstruct;
import java.io.ByteArrayOutputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.time.ZoneId;
import java.util.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.CompletableFuture;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Python人脸识别服务实现
 * 使用Python的face_recognition库进行人脸识别
 */
@Slf4j
@Service("pythonFaceRecognitionService")
@Primary
public class PythonFaceRecognitionServiceImpl implements FaceRecognitionService {

    @Autowired
    private RestTemplate restTemplate;

    @Value("${python.face.recognition.url:http://dr-driver-python-face:5000}")
    private String pythonServiceUrl;
    @Value("${python.face.api-token:}")
    private String pythonApiToken;
    @Value("${python.face.recognition.enabled:true}")
    private boolean faceRecognitionEnabled = true;
    private boolean serviceAvailable = false;
    @Autowired
    private DriverUserService driverUserService;
    @Autowired
    private UploadService uploadService;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    // Redis缓存键前缀
    private static final String CACHE_KEY_FACE_IMAGE = "face:image:";
    private static final String CACHE_KEY_FACE_ENCODING = "face:encoding:";
    private static final String CACHE_KEY_USER_ACCESS = "face:user:access:";
    private static final String CACHE_KEY_LOGIN_FAILURE = "face:login:failure:";
    private static final String CACHE_KEY_IP_FAILURE = "face:ip:failure:";
    
    // Redis缓存过期时间（秒）
    private static final long EXPIRE_FACE_IMAGE = 24 * 60 * 60; // 24小时
    private static final long EXPIRE_FACE_ENCODING = 24 * 60 * 60; // 24小时
    private static final long EXPIRE_USER_ACCESS = 7 * 24 * 60 * 60; // 7天
    private static final long EXPIRE_LOGIN_FAILURE = 60 * 60; // 1小时
    private static final long EXPIRE_IP_FAILURE = 60 * 60; // 1小时
    
    // 登录失败次数限制
    private static final int MAX_LOGIN_FAILURES = 5;
    
    // 监控指标
    private final AtomicLong totalLoginAttempts = new AtomicLong(0);
    private final AtomicLong successfulLogins = new AtomicLong(0);
    private final AtomicLong failedLogins = new AtomicLong(0);
    private final AtomicLong cacheHits = new AtomicLong(0);
    private final AtomicLong cacheMisses = new AtomicLong(0);
    private final AtomicLong totalRegisterAttempts = new AtomicLong(0);
    private final AtomicLong successfulRegisters = new AtomicLong(0);
    private final AtomicLong failedRegisters = new AtomicLong(0);
    private final AtomicLong totalUpdateAttempts = new AtomicLong(0);
    private final AtomicLong successfulUpdates = new AtomicLong(0);
    private final AtomicLong failedUpdates = new AtomicLong(0);
    private final AtomicLong totalApiCalls = new AtomicLong(0);
    private final AtomicLong successfulApiCalls = new AtomicLong(0);
    private final AtomicLong failedApiCalls = new AtomicLong(0);
    private final AtomicLong totalImageProcessingTime = new AtomicLong(0);
    private final AtomicLong imageProcessingCount = new AtomicLong(0);

    // 缓存预热锁，防止并发重复加载
    private final java.util.concurrent.atomic.AtomicBoolean cachePreloadLock = new java.util.concurrent.atomic.AtomicBoolean(false);

    @Autowired
    private RetryUtil retryUtil;
    
    @Autowired
    private AppJwtConfig appJwtConfig;

    @PostConstruct
    public void initService() {
        // 如果未启用人脸识别服务，直接跳过
        if (!faceRecognitionEnabled) {
            log.info("Python 人脸识别服务已禁用（配置 python.face.recognition.enabled=false）");
            return;
        }

        try {
            String healthUrl = pythonServiceUrl + "/health";
            ResponseEntity<Map> response = restTemplate.getForEntity(healthUrl, Map.class);
            if (response.getStatusCode() == HttpStatus.OK) {
                serviceAvailable = true;
                log.info("Python 人脸识别服务健康检查通过");

                // 缓存预热：异步预加载活跃用户的人脸特征，不阻塞应用启动
                CompletableFuture.runAsync(() -> {
                    try {
                        preloadActiveUsersCache();
                    } catch (Exception e) {
                        log.warn("缓存预热失败，不影响主服务: {}", e.getMessage());
                    }
                });
            } else {
                serviceAvailable = false;
                log.warn("Python 人脸识别服务健康检查失败，状态码: {}", response.getStatusCode());
                log.info("由于健康检查失败，Python 人脸识别服务已禁用，但应用仍可启动");
            }
        } catch (Throwable e) {
            serviceAvailable = false;
            log.warn("初始化 Python 人脸识别服务失败: {}", e.getMessage());
            log.info("由于初始化失败，Python 人脸识别服务已禁用，但应用仍可启动");
        }
    }
    
    /**
     * 定时健康检查，确保Python服务恢复后自动启用
     */
    @Scheduled(fixedRate = 60000) // 每分钟检查一次
    public void checkServiceHealth() {
        // 如果未启用人脸识别服务，跳过健康检查
        if (!faceRecognitionEnabled) {
            return;
        }

        try {
            String healthUrl = pythonServiceUrl + "/health";
            ResponseEntity<Map> response = restTemplate.getForEntity(healthUrl, Map.class);
            if (response.getStatusCode() == HttpStatus.OK) {
                if (!serviceAvailable) {
                    serviceAvailable = true;
                    log.info("Python 人脸识别服务健康检查通过，服务已启用");
                    // 重新预热缓存
                    preloadActiveUsersCache();
                }
            } else {
                if (serviceAvailable) {
                    serviceAvailable = false;
                    log.error("Python 人脸识别服务健康检查失败，状态码: {}", response.getStatusCode());
                    log.warn("Python 人脸识别服务已禁用");
                }
            }
        } catch (Exception e) {
            if (serviceAvailable) {
                serviceAvailable = false;
                log.error("Python 人脸识别服务健康检查异常", e);
                log.warn("Python 人脸识别服务已禁用");
            }
        }
    }
    
    /**
     * 缓存预热：预加载活跃用户的人脸特征
     * 使用原子锁防止并发重复加载
     */
    private void preloadActiveUsersCache() {
        // 尝试获取锁，如果已经有其他线程在预热，则直接返回
        if (!cachePreloadLock.compareAndSet(false, true)) {
            log.info("缓存预热正在进行中，跳过本次预热");
            return;
        }
        
        try {
            log.info("开始缓存预热...");
            // 分批加载，避免一次性加载过多用户
            int batchSize = 20;
            int offset = 0;
            boolean hasMore = true;
            int totalLoaded = 0;
            
            while (hasMore) {
                java.util.List<DriverUser> activeUsers = driverUserService.list(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.dr.driver.service.entity.DriverUser>()
                        .isNotNull(DriverUser::getFaceUrl)
                        .eq(DriverUser::getFaceVerified, 1)
                        .isNotNull(DriverUser::getLastLoginTime)
                        .ge(DriverUser::getLastLoginTime, LocalDateTime.now().minusDays(7))
                        .last("LIMIT " + batchSize + " OFFSET " + offset)
                );
                
                if (activeUsers.isEmpty()) {
                    hasMore = false;
                    break;
                }
                
                log.info("缓存预热：处理第 {} 批用户，共 {} 个用户", (offset / batchSize) + 1, activeUsers.size());
                
                for (DriverUser user : activeUsers) {
                    try {
                        String userIdStr = String.valueOf(user.getId());
                        String faceUrl = user.getFaceUrl();
                        
                        if (faceUrl != null && !faceUrl.isEmpty()) {
                            // 检查缓存是否已存在，避免重复加载
                            if (redisTemplate.opsForValue().get(CACHE_KEY_FACE_ENCODING + userIdStr) != null) {
                                log.debug("缓存已存在，跳过，userId: {}", userIdStr);
                                continue;
                            }
                            
                            // 使用安全的下载方法
                            byte[] imageBytes = downloadFaceImageSafely(faceUrl);
                            if (imageBytes != null) {
                                // 提取人脸特征向量
                                java.util.List<Double> faceEncoding = extractFaceEncoding(imageBytes);
                                if (faceEncoding != null) {
                                    // 缓存人脸特征向量到Redis（只缓存特征向量，不缓存图片字节）
                                    redisTemplate.opsForValue().set(CACHE_KEY_FACE_ENCODING + userIdStr, faceEncoding, EXPIRE_FACE_ENCODING, TimeUnit.SECONDS);
                                    totalLoaded++;
                                    log.debug("缓存预热成功，userId: {}", userIdStr);
                                }
                            }
                        }
                    } catch (Exception e) {
                        log.warn("缓存预热失败，userId: {}, 错误: {}", user.getId(), e.getMessage());
                    }
                }
                
                offset += batchSize;
                // 短暂休眠，避免数据库压力过大
                Thread.sleep(100);
            }
            
            log.info("缓存预热完成，共加载 {} 个用户特征", totalLoaded);
        } catch (Exception e) {
            log.error("缓存预热发生异常", e);
        } finally {
            // 释放锁
            cachePreloadLock.set(false);
        }
    }

 

    @Override
    public boolean registerFace(Long userId, byte[] imageBytes) {
        totalRegisterAttempts.incrementAndGet();

        try {
            // 验证用户是否存在
            DriverUser du = driverUserService.getById(userId);
            if (du == null) {
                log.warn("用户 {} 不存在", userId);
                return false;
            }

            // 第一步：先提取人脸特征（必须在上传图片之前完成）
            if (serviceAvailable) {
                Map<String, Object> requestData = new HashMap<>();
                requestData.put("image", Base64.getEncoder().encodeToString(imageBytes));
                String extractUrl = pythonServiceUrl + "/api/face/extract";
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestData, headers);

                ResponseEntity<Map> response;
                try {
                    response = restTemplate.postForEntity(extractUrl, requestEntity, Map.class);
                } catch (Exception e) {
                    log.error("调用Python人脸特征提取服务异常: {}, URL: {}", e.getMessage(), extractUrl, e);
                    failedRegisters.incrementAndGet();
                    return false;
                }

                if (response.getStatusCode() == HttpStatus.OK) {
                    Map<String, Object> body = response.getBody();
                    if (body == null || !Boolean.TRUE.equals(body.get("success")) || !(body.get("face_encoding") instanceof java.util.List)) {
                        String errorMsg = body != null && body.get("error") != null ? body.get("error").toString() : "人脸特征提取失败";
                        log.warn("用户 {} 的人脸特征提取失败: {}", userId, errorMsg);
                        failedRegisters.incrementAndGet();
                        return false;
                    }
                    log.info("用户 {} 的人脸特征提取成功", userId);

                    // 缓存人脸图片和特征到Redis
                    redisTemplate.opsForValue().set(CACHE_KEY_FACE_IMAGE + userId, imageBytes, EXPIRE_FACE_IMAGE, TimeUnit.SECONDS);
                    java.util.List<Double> faceEncoding = (List<Double>) body.get("face_encoding");
                    redisTemplate.opsForValue().set(CACHE_KEY_FACE_ENCODING + userId, faceEncoding, EXPIRE_FACE_ENCODING, TimeUnit.SECONDS);
                } else {
                    log.warn("调用Python服务失败，状态码: {}, URL: {}", response.getStatusCode(), extractUrl);
                    failedRegisters.incrementAndGet();
                    return false;
                }
            } else {
                // 服务不可用，无法提取人脸特征
                log.warn("Python 人脸识别服务不可用，人脸注册失败");
                failedRegisters.incrementAndGet();
                return false;
            }

            // 第二步：人脸特征提取成功后，再上传图片到腾讯云
            String fileKey = uploadFaceImageAndReturnUrl(String.valueOf(userId), imageBytes);
            if (fileKey == null) {
                log.error("用户 {} 的人脸图片上传失败", userId);
                failedRegisters.incrementAndGet();
                return false;
            }

            log.info("用户 {} 的人脸图片上传成功", userId);

            // 第三步：更新用户信息
            du.setFaceUrl(fileKey);
            du.setFaceVerified(1);
            boolean updateSuccess = driverUserService.updateById(du);

            if (updateSuccess) {
                log.info("用户 {} 的人脸注册完成", userId);
                successfulRegisters.incrementAndGet();
                return true;
            } else {
                log.error("更新用户人脸信息失败，userId: {}", userId);
                failedRegisters.incrementAndGet();
                return false;
            }
        } catch (Exception e) {
            log.error("人脸注册异常", e);
            failedRegisters.incrementAndGet();
            return false;
        }
    }

    @Override
    public boolean registerFace(Long userId, InputStream inputStream, String imageType) {
        totalRegisterAttempts.incrementAndGet();

        try {
            // 使用传入的userId，不再从token中获取
            if (userId == null) {
                log.warn("用户ID不能为空");
                failedRegisters.incrementAndGet();
                return false;
            }

            // 将InputStream转换为byte数组，并确保关闭流
            byte[] imageBytes;
            try {
                imageBytes = inputStreamToByteArray(inputStream);
            } finally {
                // 确保关闭InputStream，避免资源泄漏
                try {
                    if (inputStream != null) {
                        inputStream.close();
                    }
                } catch (IOException e) {
                    log.warn("关闭InputStream时发生异常", e);
                }
            }
            // 调用已有的registerFace方法
            return registerFace(userId, imageBytes);
        } catch (Exception e) {
            failedRegisters.incrementAndGet();
            log.error("人脸注册异常", e);
            return false;
        }
    }

    @Override
    public Map<String, Object> recognizeFace(byte[] imageBytes) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);

        if (!serviceAvailable) {
            log.error("Python 人脸识别服务不可用，识别功能已禁用");
            result.put("error", "人脸识别服务暂时不可用，请稍后重试");
            return result;
        }

        try {
            // 先提取当前图像的特征向量
            java.util.List<Double> encoding1 = extractFaceEncoding(imageBytes);
            if (encoding1 == null) {
                result.put("error", "未检测到人脸，请确保面部清晰可见");
                return result;
            }

            // 第一层：比对最近活跃的用户（快速匹配）
            log.info("开始第一层比对：最近活跃的用户");
            Map<String, Object> activeUserResult = compareWithActiveUsers(encoding1);
            if (activeUserResult != null) {
                return activeUserResult;
            }

            // 第二层：比对所有已注册人脸的用户（兜底匹配）
            log.info("开始第二层比对：所有已注册人脸的用户");
            Map<String, Object> allUsersResult = compareWithAllRegisteredUsers(encoding1);
            if (allUsersResult != null) {
                return allUsersResult;
            }

            result.put("error", "未找到匹配的人脸信息，请确保是本人操作");
            return result;
        } catch (Exception e) {
            log.error("人脸识别调用发生异常", e);
            result.put("error", "人脸识别过程发生异常，请稍后重试");
            return result;
        }
    }

    /**
     * 第一层比对：与最近活跃的用户进行比对
     */
    private Map<String, Object> compareWithActiveUsers(java.util.List<Double> encoding1) {
        List<DriverUser> activeUsers = driverUserService.list(
            new LambdaQueryWrapper<DriverUser>()
                .isNotNull(DriverUser::getFaceUrl)
                .eq(DriverUser::getFaceVerified, 1)
                .isNotNull(DriverUser::getLastLoginTime)
                .ge(DriverUser::getLastLoginTime, LocalDateTime.now().minusMonths(1))
                .orderByDesc(DriverUser::getLastLoginTime)
                .last("LIMIT 100")
        );

        if (activeUsers.isEmpty()) {
            log.info("没有找到最近活跃的用户");
            return null;
        }

        log.info("找到 {} 个最近活跃的用户，开始比对", activeUsers.size());
        return compareWithUsers(encoding1, activeUsers, "最近活跃用户");
    }

    /**
     * 第二层比对：与所有已注册人脸的用户进行比对
     * 优化：使用分页查询，减少内存占用，提高响应速度
     */
    private Map<String, Object> compareWithAllRegisteredUsers(java.util.List<Double> encoding1) {
        int pageSize = 100; // 每页处理100个用户
        int pageNum = 1;
        int totalUsers = 0;
        
        log.info("开始第二层比对：所有已注册人脸的用户（分页处理）");
        
        while (true) {
            // 分页查询用户
            List<DriverUser> users = driverUserService.list(
                new LambdaQueryWrapper<DriverUser>()
                    .isNotNull(DriverUser::getFaceUrl)
                    .eq(DriverUser::getFaceVerified, 1)
                    .last("LIMIT " + pageSize + " OFFSET " + (pageNum - 1) * pageSize)
            );
            
            if (users.isEmpty()) {
                break;
            }
            
            totalUsers += users.size();
            log.debug("处理第 {} 页，共 {} 个用户", pageNum, users.size());
            
            // 与当前页的用户进行比对
            Map<String, Object> result = compareWithUsers(encoding1, users, "所有已注册用户");
            if (result != null) {
                log.info("在第 {} 页找到匹配用户，共处理 {} 个用户", pageNum, totalUsers);
                return result;
            }
            
            pageNum++;
            
            // 短暂休眠，避免数据库压力过大
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        
        log.info("第二层比对完成，共处理 {} 个用户，未找到匹配", totalUsers);
        return null;
    }

    /**
     * 与用户列表进行比对
     */
    private Map<String, Object> compareWithUsers(java.util.List<Double> encoding1, List<DriverUser> users, String userType) {
        for (DriverUser user : users) {
            try {
                String userIdStr = String.valueOf(user.getId());
                String faceUrl = user.getFaceUrl();
                if (faceUrl == null || faceUrl.isEmpty()) {
                    continue;
                }

                // 尝试从Redis缓存获取人脸特征向量
                @SuppressWarnings("unchecked")
                java.util.List<Double> enc2List = (java.util.List<Double>) redisTemplate.opsForValue().get(CACHE_KEY_FACE_ENCODING + userIdStr);
                if (enc2List != null) {
                    cacheHits.incrementAndGet();
                    log.debug("人脸特征Redis缓存命中，userId: {}", userIdStr);
                } else {
                    cacheMisses.incrementAndGet();
                    // 直接使用faceUrl下载图片，避免使用viewFile接口返回的临时URL
                    HttpHeaders headers = new HttpHeaders();
                    ResponseEntity<byte[]> imageResp = restTemplate.exchange(
                        faceUrl,
                        HttpMethod.GET,
                        new HttpEntity<>(headers),
                        byte[].class
                    );

                    if (imageResp.getStatusCode() != HttpStatus.OK || imageResp.getBody() == null) {
                        log.warn("下载用户 {} 的人脸图片失败", user.getId());
                        continue;
                    }
                    byte[] dbImageBytes = imageResp.getBody();

                    // 提取数据库中人脸图片的特征向量
                    enc2List = extractFaceEncoding(dbImageBytes);
                    if (enc2List == null) {
                        log.warn("提取用户 {} 的人脸特征失败", user.getId());
                        continue;
                    }
                    // 缓存人脸特征向量到Redis（只缓存特征向量，不缓存图片字节）
                    redisTemplate.opsForValue().set(CACHE_KEY_FACE_ENCODING + userIdStr, enc2List, EXPIRE_FACE_ENCODING, TimeUnit.SECONDS);
                }
                log.debug("用户 {} 的人脸特征从缓存获取成功", user.getId());

                // 比对两个人脸特征
                Map<String, Object> compareResult = compareFaceEncodings(encoding1, enc2List);
                if (compareResult != null && (boolean) compareResult.get("success")) {
                    log.info("人脸识别成功（{}），userId: {}, 置信度: {}, 分数: {}", 
                            userType, user.getId(), compareResult.get("confidence"), compareResult.get("score"));
                    Map<String, Object> result = new HashMap<>();
                    result.put("success", true);
                    result.put("userId", String.valueOf(user.getId()));
                    result.put("score", compareResult.get("score"));
                    result.put("confidence", compareResult.get("confidence"));
                    return result;
                }
            } catch (Exception e) {
                log.warn("处理用户 {} 的人脸比对时发生异常", user.getId(), e);
                continue;
            }
        }
        return null;
    }
    
    /**
     * 提取人脸特征向量
     * 优化：区分可重试错误和不可重试的业务错误
     */
    private List<Double> extractFaceEncoding(byte[] imageBytes) {
        try {
            Map<String, Object> extractReq = new HashMap<>();
            extractReq.put("image", Base64.getEncoder().encodeToString(imageBytes));
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            if (pythonApiToken != null && !pythonApiToken.isEmpty()) {
                headers.set("X-Api-Token", pythonApiToken);
            }
            HttpEntity<Map<String, Object>> extractEntity = new HttpEntity<>(extractReq, headers);
            String extractUrl = pythonServiceUrl + "/api/face/extract";
            
            // 使用自定义重试逻辑，区分可重试错误和不可重试错误
            ResponseEntity<com.dr.driver.service.dto.face.ExtractResponse> extractResp = 
                    executeWithSmartRetry(() -> restTemplate.postForEntity(extractUrl, extractEntity, 
                            com.dr.driver.service.dto.face.ExtractResponse.class), "人脸特征提取");
            
            if (extractResp == null) {
                return null;
            }
            
            if (extractResp.getStatusCode() != HttpStatus.OK || extractResp.getBody() == null) {
                log.warn("人脸特征提取失败，状态码: {}", extractResp.getStatusCode());
                return null;
            }
            
            // 业务错误（如未检测到人脸）不需要重试，直接返回null
            if (!extractResp.getBody().isSuccess()) {
                String errorMsg = extractResp.getBody().getError();
                // 未检测到人脸是业务错误，不需要重试，也不打印warn日志
                if (isNoFaceDetectedError(errorMsg)) {
                    log.debug("未检测到人脸: {}", errorMsg);
                } else {
                    log.warn("人脸特征提取业务失败: {}", errorMsg);
                }
                return null;
            }
            
            java.util.List<Double> encList = extractResp.getBody().getFace_encoding();
            if (encList == null || encList.size() != 128) {
                log.warn("人脸特征格式错误，长度: {}", encList != null ? encList.size() : 0);
                return null;
            }
            
            return encList;
        } catch (Exception e) {
            log.warn("提取人脸特征时发生异常", e);
            return null;
        }
    }
    
    /**
     * 判断是否为"未检测到人脸"的错误
     */
    private boolean isNoFaceDetectedError(String errorMsg) {
        if (errorMsg == null) {
            return false;
        }
        String lowerMsg = errorMsg.toLowerCase();
        return lowerMsg.contains("no face") || 
               lowerMsg.contains("未检测到人脸") ||
               lowerMsg.contains("face not detected") ||
               lowerMsg.contains("no face detected") ||
               lowerMsg.contains("人脸") && lowerMsg.contains("检测");
    }
    
    /**
     * 智能重试执行器
     * 只对网络错误、服务不可用等可重试错误进行重试
     * 对业务错误（如未检测到人脸）直接返回，不重试
     */
    private <T> T executeWithSmartRetry(RetryUtil.RetryCallback<T> callback, String operationName) {
        int maxRetries = 2; // 最多重试2次
        long baseInterval = 500; // 基础间隔500ms
        
        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                return callback.doExecute();
            } catch (org.springframework.web.client.ResourceAccessException e) {
                // 网络连接错误，可以重试
                if (attempt < maxRetries) {
                    long sleepTime = baseInterval * (1 << attempt);
                    log.warn("{}网络连接失败，第{}次重试，{}ms后重试，原因：{}", 
                            operationName, attempt + 1, sleepTime, e.getMessage());
                    try {
                        Thread.sleep(sleepTime);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return null;
                    }
                } else {
                    log.error("{}网络连接失败，重试{}次后仍失败", operationName, maxRetries);
                    return null;
                }
            } catch (org.springframework.web.client.HttpServerErrorException e) {
                // 服务器错误（5xx），可以重试
                if (attempt < maxRetries && e.getStatusCode().value() >= 500) {
                    long sleepTime = baseInterval * (1 << attempt);
                    log.warn("{}服务器错误，第{}次重试，{}ms后重试，状态码：{}", 
                            operationName, attempt + 1, sleepTime, e.getStatusCode());
                    try {
                        Thread.sleep(sleepTime);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return null;
                    }
                } else {
                    log.error("{}服务器错误，重试{}次后仍失败，状态码：{}", 
                            operationName, maxRetries, e.getStatusCode());
                    return null;
                }
            } catch (Exception e) {
                // 其他错误（如4xx客户端错误），不重试
                log.warn("{}发生不可重试错误: {}", operationName, e.getMessage());
                return null;
            }
        }
        return null;
    }
    
    /**
     * 比对两个人脸特征向量
     * 优化：使用智能重试，区分可重试错误和不可重试的业务错误
     */
    private Map<String, Object> compareFaceEncodings(java.util.List<Double> encoding1, java.util.List<Double> encoding2) {
        try {
            Map<String, Object> compareReq = new HashMap<>();
            compareReq.put("encoding1", encoding1);
            compareReq.put("encoding2", encoding2);
            compareReq.put("mode", "secure");
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            if (pythonApiToken != null && !pythonApiToken.isEmpty()) {
                headers.set("X-Api-Token", pythonApiToken);
            }
            
            HttpEntity<Map<String, Object>> compareEntity = new HttpEntity<>(compareReq, headers);
            String compareUrl = pythonServiceUrl + "/api/face/compare";
            
            // 使用智能重试逻辑
            ResponseEntity<com.dr.driver.service.dto.face.CompareResponse> compareResp = 
                    executeWithSmartRetry(() -> restTemplate.postForEntity(compareUrl, compareEntity, 
                            com.dr.driver.service.dto.face.CompareResponse.class), "人脸特征比对");
            
            if (compareResp == null) {
                return null;
            }

            if (compareResp.getStatusCode() == HttpStatus.OK && compareResp.getBody() != null) {
                Boolean isMatch = compareResp.getBody().getResult().getIs_match();
                Double score = compareResp.getBody().getResult().getScore();
                String confidence = compareResp.getBody().getResult().getConfidence_level();

                Map<String, Object> result = new HashMap<>();
                result.put("success", Boolean.TRUE.equals(isMatch));
                result.put("score", score);
                result.put("confidence", confidence);
                return result;
            } else {
                if (compareResp.getStatusCode() != HttpStatus.OK) {
                    log.warn("调用Python人脸对比服务失败，状态码: {}", compareResp.getStatusCode());
                } else if (compareResp.getBody() == null) {
                    log.warn("调用Python人脸对比服务失败，返回结果为空");
                }
            }
        } catch (Exception e) {
            log.warn("人脸特征比对时发生异常: {}", e.getMessage());
        }
        return null;
    }
    
    /**
     * 获取监控指标
     */
    public Map<String, Object> getMetrics() {
        Map<String, Object> metrics = new HashMap<>();
        metrics.put("totalLoginAttempts", totalLoginAttempts.get());
        metrics.put("successfulLogins", successfulLogins.get());
        metrics.put("failedLogins", failedLogins.get());
        metrics.put("totalRegisterAttempts", totalRegisterAttempts.get());
        metrics.put("successfulRegisters", successfulRegisters.get());
        metrics.put("failedRegisters", failedRegisters.get());
        metrics.put("totalUpdateAttempts", totalUpdateAttempts.get());
        metrics.put("successfulUpdates", successfulUpdates.get());
        metrics.put("failedUpdates", failedUpdates.get());
        metrics.put("cacheHits", cacheHits.get());
        metrics.put("cacheMisses", cacheMisses.get());
        // Redis缓存大小统计（使用键的数量）
        metrics.put("cacheSize", getRedisKeyCount(CACHE_KEY_FACE_ENCODING + "*"));
        metrics.put("faceImageCacheSize", getRedisKeyCount(CACHE_KEY_FACE_IMAGE + "*"));
        metrics.put("userAccessCacheSize", getRedisKeyCount(CACHE_KEY_USER_ACCESS + "*"));
        metrics.put("loginFailureCacheSize", getRedisKeyCount(CACHE_KEY_LOGIN_FAILURE + "*"));
        metrics.put("totalApiCalls", totalApiCalls.get());
        metrics.put("successfulApiCalls", successfulApiCalls.get());
        metrics.put("failedApiCalls", failedApiCalls.get());
        metrics.put("totalImageProcessingTime", totalImageProcessingTime.get());
        metrics.put("imageProcessingCount", imageProcessingCount.get());
        metrics.put("serviceAvailable", serviceAvailable);
        // 计算缓存命中率
        long totalCacheAccesses = cacheHits.get() + cacheMisses.get();
        double cacheHitRate = totalCacheAccesses > 0 ? (double) cacheHits.get() / totalCacheAccesses : 0.0;
        metrics.put("cacheHitRate", cacheHitRate);
        // 计算平均图像处理时间
        long totalTime = totalImageProcessingTime.get();
        long count = imageProcessingCount.get();
        double avgProcessingTime = count > 0 ? (double) totalTime / count : 0.0;
        metrics.put("avgImageProcessingTimeMs", avgProcessingTime);
        return metrics;
    }
    
    /**
     * 重置监控指标
     */
    public void resetMetrics() {
        totalLoginAttempts.set(0);
        successfulLogins.set(0);
        failedLogins.set(0);
        totalRegisterAttempts.set(0);
        successfulRegisters.set(0);
        failedRegisters.set(0);
        totalUpdateAttempts.set(0);
        successfulUpdates.set(0);
        failedUpdates.set(0);
        cacheHits.set(0);
        cacheMisses.set(0);
        totalApiCalls.set(0);
        successfulApiCalls.set(0);
        failedApiCalls.set(0);
        totalImageProcessingTime.set(0);
        imageProcessingCount.set(0);
        log.info("监控指标已重置");
    }

    private String uploadFaceImageAndReturnUrl(String userId, byte[] imageBytes) {
        try {
            String filename = "face_" + userId + "_" + System.currentTimeMillis() + ".jpg";
            MultipartFile file = new MultipartFile() {
                @Override
                public String getName() {
                    return "file";
                }
                @Override
                public String getOriginalFilename() {
                    return filename;
                }
                @Override
                public String getContentType() {
                    return "image/jpeg";
                }
                @Override
                public boolean isEmpty() {
                    return imageBytes == null || imageBytes.length == 0;
                }
                @Override
                public long getSize() {
                    return imageBytes.length;
                }
                @Override
                public byte[] getBytes() {
                    return imageBytes;
                }
                @Override
                public java.io.InputStream getInputStream() {
                    return new java.io.ByteArrayInputStream(imageBytes);
                }
                @Override
                public void transferTo(java.io.File dest) throws IOException, IllegalStateException {
                    java.nio.file.Files.write(dest.toPath(), imageBytes);
                }
            };
            LocalDate now = LocalDate.now();
            String dist = "face/" + now.format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "/" + userId;
            log.info("开始上传人脸图片，userId: {}, dist: {}", userId, dist);
            CommonResponse<Object> resp = uploadService.uploadFile(file, dist);
            log.info("上传响应: code={}, msg={}, data={}", resp != null ? resp.getCode() : null, resp != null ? resp.getMsg() : null, resp != null ? resp.getData() : null);
            if (resp != null && resp.getCode() == 1 && resp.getData() instanceof Map) {
                Object urlObj = ((Map<?, ?>) resp.getData()).get("url");
                log.info("获取到URL: {}", urlObj);
                if (urlObj != null) {
                    return String.valueOf(urlObj);
                }
            }
            log.warn("上传人脸图片失败，条件不满足: resp={}, code={}, dataType={}", resp, resp != null ? resp.getCode() : null, resp != null && resp.getData() != null ? resp.getData().getClass() : null);
        } catch (Exception e) {
            log.warn("通过UploadService上传人脸图片失败，userId: {}, 错误: {}", userId, e.getMessage(), e);
        }
        return null;
    }

    @Override
    public Object faceLogin(InputStream inputStream, String imageType) {
        // 调用带IP参数的方法，默认IP为null
        return faceLogin(inputStream, imageType, null);
    }
    
    @Override
    public Object faceLogin(InputStream inputStream, String imageType, String ip) {
        totalLoginAttempts.incrementAndGet();
        
        // 检查IP限流（如果IP不为null）
        if (ip != null && checkIpRateLimit(ip)) {
            failedLogins.incrementAndGet();
            log.warn("IP {} 登录失败次数超过限制", ip);
            return createErrorResponse("登录失败次数过多，请稍后重试");
        }
        
        if (!serviceAvailable) {
            failedLogins.incrementAndGet();
            if (ip != null) {
                incrementIpFailure(ip);
            }
            log.error("Python 人脸识别服务不可用，登录功能已禁用");
            return createErrorResponse("人脸识别服务暂时不可用，请使用密码登录");
        }

        try {
            // 将InputStream转换为byte数组，并确保关闭流
            byte[] imageBytes;
            try {
                imageBytes = inputStreamToByteArray(inputStream);
            } finally {
                // 确保关闭InputStream，避免资源泄漏
                try {
                    if (inputStream != null) {
                        inputStream.close();
                    }
                } catch (IOException e) {
                    log.warn("关闭InputStream时发生异常", e);
                }
            }
            
            // 验证图片是否有效
            if (!validateImage(imageBytes)) {
                failedLogins.incrementAndGet();
                if (ip != null) {
                    incrementIpFailure(ip);
                }
                return createErrorResponse("无效的图片，请确保是有效的图片文件");
            }
            
            // 检查图片格式
            if (!isValidImageFormat(imageType)) {
                failedLogins.incrementAndGet();
                if (ip != null) {
                    incrementIpFailure(ip);
                }
                log.warn("不支持的图片格式: {}", imageType);
                return createErrorResponse("不支持的图片格式，请上传jpg、png或jpeg格式的图片");
            }
            
            // 调用人脸识别方法
            Map<String, Object> recognitionResult = recognizeFace(imageBytes);
            
            if ((boolean) recognitionResult.get("success")) {
                // 获取识别结果
                String userIdStr = (String) recognitionResult.get("userId");
                String confidence = (String) recognitionResult.get("confidence");
                
                // 检查用户登录失败次数
                if (checkLoginFailureLimit(userIdStr)) {
                    failedLogins.incrementAndGet();
                    if (ip != null) {
                        incrementIpFailure(ip);
                    }
                    return createErrorResponse("登录失败次数过多，请稍后重试");
                }
                
                // 获取用户信息
                Long userId = Long.valueOf(userIdStr);
                com.dr.driver.service.entity.DriverUser user = driverUserService.getById(userId);
                if (user == null) {
                    failedLogins.incrementAndGet();
                    if (ip != null) {
                        incrementIpFailure(ip);
                    }
                    log.warn("人脸登录失败，用户不存在: {}", userIdStr);
                    return createErrorResponse("用户不存在");
                }
                
                // 检查用户是否已注册人脸
                if (user.getFaceUrl() == null || user.getFaceUrl().isEmpty()) {
                    failedLogins.incrementAndGet();
                    if (ip != null) {
                        incrementIpFailure(ip);
                    }
                    log.warn("用户 {} 未注册人脸", user.getId());
                    return createErrorResponse("您尚未注册人脸，请先注册");
                }
                
                // 更新登录状态
                user.setLastLoginTime(LocalDateTime.now());
                driverUserService.updateById(user);
                
                // 生成token
                String token = appJwtConfig.createToken(user.getId(), user.getUsername());
                
                // 构建登录结果
                Map<String, Object> loginResult = new HashMap<>();
                loginResult.put("success", true);
                loginResult.put("userId", userIdStr);
                loginResult.put("confidence", confidence);
                loginResult.put("token", token);
                
                // 构建用户信息
                Map<String, Object> userInfo = buildUserInfo(user);
                loginResult.put("userInfo", userInfo);
                
                // 重置登录失败次数
                resetLoginFailure(userIdStr);
                if (ip != null) {
                    resetIpFailure(ip);
                }
                
                // 更新用户访问时间到Redis
                redisTemplate.opsForValue().set(CACHE_KEY_USER_ACCESS + userIdStr, System.currentTimeMillis(), EXPIRE_USER_ACCESS, TimeUnit.SECONDS);
                
                successfulLogins.incrementAndGet();
                log.info("人脸登录成功，userId: {}, 置信度: {}", userIdStr, confidence);
                logLoginStats();
                return loginResult;
            } else {
                failedLogins.incrementAndGet();
                if (ip != null) {
                    incrementIpFailure(ip);
                }
                String errorMsg = (String) recognitionResult.getOrDefault("error", "人脸识别失败");
                log.warn("人脸登录失败，错误信息: {}", errorMsg);
                return createErrorResponse(errorMsg);
            }
        } catch (IOException e) {
            failedLogins.incrementAndGet();
            if (ip != null) {
                incrementIpFailure(ip);
            }
            log.error("读取人脸图片失败", e);
            return createErrorResponse("图片读取失败，请重试");
        } catch (Exception e) {
            failedLogins.incrementAndGet();
            if (ip != null) {
                incrementIpFailure(ip);
            }
            log.error("人脸登录过程发生异常", e);
            return createErrorResponse("人脸识别过程发生异常，请使用密码登录");
        }
    }
    
    /**
     * 创建错误响应
     */
    private Map<String, Object> createErrorResponse(String errorMsg) {
        Map<String, Object> errorResult = new HashMap<>();
        errorResult.put("success", false);
        errorResult.put("error", errorMsg);
        return errorResult;
    }
    
    /**
     * 构建用户信息
     */
    private Map<String, Object> buildUserInfo(com.dr.driver.service.entity.DriverUser user) {
        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("userId", user.getId());
        userInfo.put("username", user.getUsername());
        userInfo.put("realName", user.getRealName());
        userInfo.put("phone", user.getPhone());
        userInfo.put("email", user.getEmail());
        userInfo.put("level", user.getLevel());
        userInfo.put("faceVerified", user.getFaceVerified());
        userInfo.put("faceUrl", user.getFaceUrl());
        userInfo.put("lastLoginTime", user.getLastLoginTime());
        return userInfo;
    }
    
    /**
     * 记录登录统计
     */
    private void logLoginStats() {
        log.info("登录统计: 总尝试={}, 成功={}, 失败={}", 
                totalLoginAttempts.get(), successfulLogins.get(), failedLogins.get());
    }
    
    /**
     * 记录更新统计
     */
    private void logUpdateStats() {
        log.info("更新统计: 总尝试={}, 成功={}, 失败={}", 
                totalUpdateAttempts.get(), successfulUpdates.get(), failedUpdates.get());
    }
    
    /**
     * 验证图片格式是否有效
     */
    private boolean isValidImageFormat(String imageType) {
        if (imageType == null || imageType.isEmpty()) {
            return false;
        }
        
        String lowerType = imageType.toLowerCase();
        return lowerType.equals("jpg") || lowerType.equals("jpeg") || lowerType.equals("png");
    }
    
    /**
     * 检查登录失败次数是否超过限制
     */
    private boolean checkLoginFailureLimit(String userId) {
        Integer failures = (Integer) redisTemplate.opsForValue().get(CACHE_KEY_LOGIN_FAILURE + userId);
        return failures != null && failures >= MAX_LOGIN_FAILURES;
    }
    
    /**
     * 增加登录失败次数
     */
    private void incrementLoginFailure(String userId) {
        String key = CACHE_KEY_LOGIN_FAILURE + userId;
        Integer failures = (Integer) redisTemplate.opsForValue().get(key);
        if (failures == null) {
            failures = 0;
        }
        redisTemplate.opsForValue().set(key, failures + 1, EXPIRE_LOGIN_FAILURE, TimeUnit.SECONDS);
    }
    
    /**
     * 重置登录失败次数
     */
    private void resetLoginFailure(String userId) {
        redisTemplate.delete(CACHE_KEY_LOGIN_FAILURE + userId);
    }
    
    /**
     * 检查IP限流
     */
    private boolean checkIpRateLimit(String ip) {
        Integer failures = (Integer) redisTemplate.opsForValue().get(CACHE_KEY_IP_FAILURE + ip);
        return failures != null && failures >= MAX_LOGIN_FAILURES * 2; // IP限制更严格
    }
    
    /**
     * 增加IP登录失败次数
     */
    private void incrementIpFailure(String ip) {
        String key = CACHE_KEY_IP_FAILURE + ip;
        Integer failures = (Integer) redisTemplate.opsForValue().get(key);
        if (failures == null) {
            failures = 0;
        }
        redisTemplate.opsForValue().set(key, failures + 1, EXPIRE_IP_FAILURE, TimeUnit.SECONDS);
    }
    
    /**
     * 重置IP登录失败次数
     */
    private void resetIpFailure(String ip) {
        redisTemplate.delete(CACHE_KEY_IP_FAILURE + ip);
    }
    
    /**
     * 获取Redis中匹配模式的键数量
     */
    private long getRedisKeyCount(String pattern) {
        try {
            return redisTemplate.keys(pattern).size();
        } catch (Exception e) {
            log.warn("获取Redis键数量失败: {}", e.getMessage());
            return 0;
        }
    }
    
    /**
     * 验证图片是否有效
     */
    private boolean validateImage(byte[] imageBytes) {
        // 检查图片大小
        if (imageBytes.length > 10 * 1024 * 1024) { // 10MB限制
            log.warn("图片大小超过限制: {} bytes", imageBytes.length);
            return false;
        }
        
        // 检查图片格式
        try {
            // 尝试读取图片元数据
            javax.imageio.ImageIO.read(new ByteArrayInputStream(imageBytes));
            return true;
        } catch (Exception e) {
            log.warn("无效的图片格式", e);
            return false;
        }
    }
    
    @Override
    public boolean updateFace(Long userId, byte[] imageBytes) {
        totalUpdateAttempts.incrementAndGet();
        
        if (!serviceAvailable) {
            failedUpdates.incrementAndGet();
            log.error("Python 人脸识别服务不可用，更新功能已禁用");
            return false;
        }

        try {
            // 验证用户是否存在
            com.dr.driver.service.entity.DriverUser du = driverUserService.getById(userId);
            if (du == null) {
                log.warn("用户 {} 不存在", userId);
                return false;
            }

            Map<String, Object> requestData = new HashMap<>();
            requestData.put("image", Base64.getEncoder().encodeToString(imageBytes));
            String extractUrl = pythonServiceUrl + "/api/face/extract";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestData, headers);
            
            ResponseEntity<Map> response = restTemplate.postForEntity(extractUrl, requestEntity, Map.class);
            
            if (response.getStatusCode() == HttpStatus.OK) {
                Map<String, Object> body = response.getBody();
                if (body != null && Boolean.TRUE.equals(body.get("success")) && body.get("face_encoding") instanceof java.util.List) {
                    log.info("用户 {} 的人脸特征提取成功", userId);
                    
                    // 上传人脸图片，并保存URL到DriverUser
                    try {
                        String faceUrl = uploadFaceImageAndReturnUrl(String.valueOf(userId), imageBytes);
                        if (faceUrl != null && !faceUrl.isEmpty()) {
                            du.setFaceUrl(faceUrl);
                            du.setFaceVerified(1);
                            driverUserService.updateById(du);
                            log.info("用户 {} 的人脸图片已上传并更新状态", userId);
                            
                            // 清除Redis缓存，确保下次获取最新数据
                            redisTemplate.delete(CACHE_KEY_FACE_IMAGE + userId);
                            redisTemplate.delete(CACHE_KEY_FACE_ENCODING + userId);
                            
                            successfulUpdates.incrementAndGet();
                            log.info("人脸信息更新成功，userId: {}", userId);
                            logUpdateStats();
                            return true;
                        } else {
                            failedUpdates.incrementAndGet();
                            log.warn("上传人脸图片失败，userId: {}", userId);
                            return false;
                        }
                    } catch (Exception ex) {
                        failedUpdates.incrementAndGet();
                        log.error("上传人脸图片或保存URL失败，userId: {}, 错误: {}", userId, ex.getMessage(), ex);
                        return false;
                    }
                } else {
                    failedUpdates.incrementAndGet();
                    String errorMsg = "人脸特征提取失败，请确保照片清晰且光线充足";
                    if (body != null && body.get("error") != null) {
                        errorMsg = String.valueOf(body.get("error"));
                    }
                    log.warn("用户 {} 人脸特征提取失败，错误信息: {}", userId, errorMsg);
                    return false;
                }
            } else {
                failedUpdates.incrementAndGet();
                log.error("用户 {} 人脸更新请求失败，状态码: {}", userId, response.getStatusCode());
                return false;
            }
        } catch (org.springframework.web.client.HttpClientErrorException e) {
            failedUpdates.incrementAndGet();
            String errorMsg = "人脸认证失败，请确保照片清晰且光线充足";
            try {
                if (e.getResponseBodyAsString() != null && !e.getResponseBodyAsString().isEmpty()) {
                    Map<String, Object> errorBody = new ObjectMapper().readValue(e.getResponseBodyAsString(), Map.class);
                    if (errorBody != null && errorBody.get("error") != null) {
                        String pythonError = String.valueOf(errorBody.get("error"));
                        // 转换为用户友好的中文提示
                        if (pythonError.contains("no face detected")) {
                            errorMsg = "未检测到人脸，请确保面部清晰可见";
                        } else if (pythonError.contains("multiple faces detected")) {
                            errorMsg = "检测到多个人脸，请确保图片中只有一个人";
                        } else if (pythonError.contains("low quality")) {
                            errorMsg = "图片质量过低，请上传清晰的照片";
                        }
                    }
                }
            } catch (Exception ex) {
                log.warn("解析错误响应失败", ex);
            }
            log.warn("用户 {} 人脸更新失败，错误: {}", userId, errorMsg);
            return false;
        } catch (Exception e) {
            failedUpdates.incrementAndGet();
            log.error("用户 {} 人脸更新发生异常", userId, e);
            return false;
        }
    }
    
    @Override
    public boolean updateFace(Long userId, InputStream inputStream, String imageType) {
        totalUpdateAttempts.incrementAndGet();
        
        if (!serviceAvailable) {
            failedUpdates.incrementAndGet();
            log.error("Python 人脸识别服务不可用，更新功能已禁用");
            return false;
        }

        try {
            // 使用传入的userId，不再从token中获取
            if (userId == null) {
                log.warn("用户ID不能为空");
                failedUpdates.incrementAndGet();
                return false;
            }

            // 将InputStream转换为byte数组，并确保关闭流
            byte[] imageBytes;
            try {
                imageBytes = inputStreamToByteArray(inputStream);
            } finally {
                // 确保关闭InputStream，避免资源泄漏
                try {
                    if (inputStream != null) {
                        inputStream.close();
                    }
                } catch (IOException e) {
                    log.warn("关闭InputStream时发生异常", e);
                }
            }
            // 调用已有的updateFace方法
            return updateFace(userId, imageBytes);
        } catch (Exception e) {
            failedUpdates.incrementAndGet();
            log.error("用户人脸更新发生异常", e);
            return false;
        }
    }

    /**
     * 将InputStream转换为byte数组
     */
    private byte[] inputStreamToByteArray(InputStream inputStream) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int nRead;
        byte[] data = new byte[16384];
        
        while ((nRead = inputStream.read(data, 0, data.length)) != -1) {
            buffer.write(data, 0, nRead);
        }
        
        buffer.flush();
        return buffer.toByteArray();
    }

    @Override
    public Map<String, Object> verifyFace(Long userId, byte[] imageBytes) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);
        if (!serviceAvailable) {
            log.error("Python 人脸识别服务不可用，验证功能已禁用");
            result.put("error", "人脸识别服务暂时不可用，请稍后重试");
            return result;
        }

        try {
            Long currentUserId = AppUserContext.getCurrentUserId();
            if (currentUserId == null) {
                log.warn("未找到当前用户信息");
                result.put("error", "未找到当前用户信息");
                return result;
            }

            if (!validateImage(imageBytes)) {
                result.put("error", "无效的图片，请确保是有效的图片文件");
                return result;
            }

            DriverUser user = driverUserService.getById(currentUserId);
            if (user == null) {
                log.warn("用户 {} 不存在", currentUserId);
                result.put("error", "用户不存在");
                return result;
            }

            String faceUrl = user.getFaceUrl();
            if (faceUrl == null || faceUrl.isEmpty()) {
                log.warn("用户 {} 未注册人脸", currentUserId);
                result.put("error", "您尚未注册人脸，请先注册");
                return result;
            }

            // 关键优化 1：使用用户ID + 人脸更新时间作为缓存键（确保一致性）
            String cacheKey;
            if (user.getFaceUpdatedAt() != null) {
                long epochMilli = user.getFaceUpdatedAt()
                        .atZone(ZoneId.systemDefault())
                        .toInstant()
                        .toEpochMilli();
                cacheKey = currentUserId + ":" + epochMilli;
            } else {
                cacheKey = currentUserId.toString();
            }
            @SuppressWarnings("unchecked")
            List<Double> storedEncoding = (List<Double>) redisTemplate.opsForValue().get(CACHE_KEY_FACE_ENCODING + cacheKey);
            if (storedEncoding == null) {
                cacheMisses.incrementAndGet();
                log.debug("人脸特征Redis缓存未命中，userId: {}", currentUserId);

                // === 使用新封装的方法下载图片（含重试）===
                byte[] storedImageBytes;
                try {
                    storedImageBytes = downloadFaceImageSafely(faceUrl);
                } catch (IOException e) {
                    log.error("下载人脸图片失败，userId: {}", currentUserId, e);
                    result.put("error", e.getMessage());
                    return result;
                }
                // ======================================

                // 提取特征
                storedEncoding = extractFaceEncoding(storedImageBytes);
                if (storedEncoding == null) {
                    log.error("从存储图片中未能提取有效人脸特征，faceUrl: {}", faceUrl);
                    result.put("error", "存储的人脸图片无效或无人脸");
                    return result;
                }

                // 缓存特征到Redis
                redisTemplate.opsForValue().set(CACHE_KEY_FACE_ENCODING + cacheKey, storedEncoding, EXPIRE_FACE_ENCODING, TimeUnit.SECONDS);
                log.debug("人脸特征Redis缓存已更新，userId: {}, cacheKey: {}", currentUserId, cacheKey);
            } else {
                cacheHits.incrementAndGet();
                log.debug("人脸特征缓存命中，userId: {}", currentUserId);
            }

            // 提取当前上传图片的特征
            List<Double> currentEncoding = extractFaceEncoding(imageBytes);
            if (currentEncoding == null) {
                result.put("error", "当前图片中未检测到人脸，请确保面部清晰可见");
                return result;
            }

            // 调用 Python 服务比对
            Map<String, Object> compareResult = compareFaceEncodings(storedEncoding, currentEncoding);
            if (compareResult == null) {
                log.error("调用Python服务进行人脸对比失败");
                result.put("error", "人脸对比服务暂时不可用，请稍后重试");
                return result;
            }

            boolean isMatch = (boolean) compareResult.get("success");
            Double score = (Double) compareResult.get("score");
            String confidence = (String) compareResult.get("confidence");

            result.put("success", isMatch);
            result.put("confidence", confidence);
            result.put("score", score);
            result.put("userId", String.valueOf(currentUserId));

            if (!isMatch) {
                result.put("error", "人脸对比失败，相似度不足");
            }

            log.info("人脸对比完成，userId: {}, 置信度: {}, 分数: {}, 是否匹配: {}", currentUserId, confidence, score, isMatch);
            return result;

        } catch (Exception e) {
            log.error("人脸对比异常", e);
            result.put("error", "人脸对比过程发生异常，请重试");
            return result;
        }
    }

    @Override
    public Map<String, Object> verifyFace(Long userId, InputStream inputStream, String imageType) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);
        
        try {
            // 使用传入的userId，不再从token中获取
            if (userId == null) {
                log.warn("用户ID不能为空");
                result.put("error", "用户ID不能为空");
                return result;
            }

            // 将InputStream转换为byte数组，并确保关闭流
            byte[] imageBytes;
            try {
                imageBytes = inputStreamToByteArray(inputStream);
            } finally {
                // 确保关闭InputStream，避免资源泄漏
                try {
                    if (inputStream != null) {
                        inputStream.close();
                    }
                } catch (IOException e) {
                    log.warn("关闭InputStream时发生异常", e);
                }
            }
            // 调用已有的verifyFace方法
            return verifyFace(userId, imageBytes);
        } catch (Exception e) {
            log.error("人脸对比异常", e);
            result.put("error", "人脸对比过程发生异常，请重试");
            return result;
        }
    }

    /**
     * 计算两个特征向量的相似度
     * @param encoding1 特征向量1
     * @param encoding2 特征向量2
     * @return 相似度（0-1）
     */
    private double calculateSimilarity(java.util.List<Double> encoding1, java.util.List<Double> encoding2) {
        if (encoding1 == null || encoding2 == null || encoding1.size() != encoding2.size()) {
            return 0.0;
        }

        double dotProduct = 0.0;
        double norm1 = 0.0;
        double norm2 = 0.0;

        for (int i = 0; i < encoding1.size(); i++) {
            dotProduct += encoding1.get(i) * encoding2.get(i);
            norm1 += encoding1.get(i) * encoding1.get(i);
            norm2 += encoding2.get(i) * encoding2.get(i);
        }

        norm1 = Math.sqrt(norm1);
        norm2 = Math.sqrt(norm2);

        if (norm1 == 0 || norm2 == 0) {
            return 0.0;
        }

        return dotProduct / (norm1 * norm2);
    }


    /**
     * 安全地下载人脸图片，解决因请求头污染导致的COS 403问题
     */
    private byte[] downloadFaceImageSafely(String faceUrl) throws IOException {
        final int maxRetries = 2;

        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            ViewFileResponse response;
            try {
                response = uploadService.viewFile(faceUrl);
            } catch (IOException e) {
                if (attempt >= maxRetries) {
                    throw new IOException("获取临时URL失败", e);
                }
                sleepSeconds(attempt + 1);
                continue;
            }

            if (response == null || !"0".equals(response.getResult()) || response.getUrl() == null) {
                if (attempt >= maxRetries) {
                    throw new IOException("viewFile 返回无效结果");
                }
                sleepSeconds(attempt + 1);
                continue;
            }

            String url = response.getUrl();
            try {
                URI uri = URI.create(url);

                //  创建一个全新的、干净的 RestTemplate 实例
                // 这个实例没有 Spring 上下文的任何污染（如拦截器、父请求头等）
                RestTemplate cleanRestTemplate = new RestTemplate();

                //  使用 HttpEntity.EMPTY 发起请求
                // 这确保了请求不会携带任何自定义 Header，只包含协议必需的 Host 头
                // 完美匹配 COS 签名参数 q-header-list=host
                ResponseEntity<byte[]> entity = cleanRestTemplate.exchange(
                        uri,
                        HttpMethod.GET,
                        HttpEntity.EMPTY,
                        byte[].class
                );

                if (entity.getStatusCode() == HttpStatus.OK && entity.getBody() != null) {
                    return entity.getBody();
                }
                // 非200状态码视为失败
                if (attempt >= maxRetries) {
                    throw new IOException("下载返回非OK状态: " + entity.getStatusCode());
                }
                sleepSeconds(attempt + 1);

            } catch (HttpClientErrorException.Forbidden e) {
                String msg = e.getMessage();
                // 同时捕获 COS 可能返回的几种“时间/签名”相关错误
                if (msg != null && (
                        msg.contains("Request has expired") ||
                                msg.contains("Signature not yet effective") ||
                                (msg.contains("AccessDenied") && msg.contains("expired"))
                )) {
                    if (attempt < maxRetries) {
                        log.warn("临时URL校验失败（可能因请求头不匹配），{}秒后重试... (attempt={})", attempt + 1, attempt + 1);
                        sleepSeconds(attempt + 1);
                        continue;
                    }
                }
                throw new IOException("下载被拒绝: " + e.getMessage(), e);

            } catch (ResourceAccessException e) {
                // 网络层异常：连接超时、DNS失败等
                if (attempt >= maxRetries) {
                    throw new IOException("网络异常（已重试" + maxRetries + "次）", e);
                }
                log.warn("网络异常，{}秒后重试: {}", attempt + 1, e.getMessage());
                sleepSeconds(attempt + 1);

            } catch (Exception e) {
                if (attempt >= maxRetries) {
                    throw new IOException("下载异常（已重试" + maxRetries + "次）", e);
                }
                log.warn("下载异常，{}秒后重试: {}", attempt + 1, e.getMessage());
                sleepSeconds(attempt + 1);
            }
        }

        throw new IOException("下载失败（达到最大重试次数）");
    }

    // 辅助方法：线程安全的休眠
    private void sleepSeconds(int seconds) {
        try {
            Thread.sleep(seconds * 1000L);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("线程中断", e);
        }
    }
}
