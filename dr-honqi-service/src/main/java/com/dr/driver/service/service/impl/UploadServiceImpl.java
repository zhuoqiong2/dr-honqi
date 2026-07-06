package com.dr.driver.service.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.dr.driver.common.common.constant.UploadApiConstants;
import com.dr.driver.common.common.dto.response.UploadFileResponse;
import com.dr.driver.common.common.dto.response.ViewFileResponse;
import com.dr.driver.common.common.util.DrLogTokenUtil;
import com.dr.driver.common.common.util.RetryUtil;
import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.service.service.UploadService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Service
public class UploadServiceImpl implements UploadService {

    @Value("${upload.api.base-url}")
    private String baseUrl;

    @Value("${upload.api.base-bucket}")
    private String bucket;

    @Resource
    private RestTemplate restTemplate;
    @Autowired
    private RetryUtil retryUtil;
    private volatile String cachedToken;
    private volatile long tokenFetchedAt = 0L;
    private static final long TOKEN_TTL_MS = 55 * 60 * 1000;

    /**
     * 允许上传的文件类型白名单
     */
    private static final Set<String> ALLOWED_FILE_TYPES = new HashSet<>(Arrays.asList(
            // 图片
            "jpg", "jpeg", "png", "gif", "bmp", "webp",
            // 文档
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt",
            // 视频
            "mp4", "avi", "mov", "wmv", "flv", "mkv",
            // 音频
            "mp3", "wav", "ogg", "flac",
            // 压缩包
            "zip", "rar", "7z", "tar", "gz"
    ));

    /**
     * 禁止上传的危险文件类型
     */
    private static final Set<String> FORBIDDEN_FILE_TYPES = new HashSet<>(Arrays.asList(
            "exe", "sh", "bat", "cmd", "ps1", "vbs", "js", "jsp",
            "asp", "php", "cgi", "pl", "py", "rb", "go", "jar",
            "war", "class", "so", "dll", "sys", "msi", "deb", "rpm"
    ));

    /**
     * 时间格式化器：生成yyyyMMddHHmmssSSS格式的文件名
     * 精确到毫秒，避免并发上传时文件名冲突
     */
    private static final SimpleDateFormat FILE_NAME_FORMATTER;

    static {
        // 初始化时间格式化器，使用UTC时间避免时区问题
        FILE_NAME_FORMATTER = new SimpleDateFormat("yyyyMMddHHmmssSSS", Locale.US);
        FILE_NAME_FORMATTER.setTimeZone(TimeZone.getTimeZone("UTC"));
    }

    /**
     * 创建通用请求头
     */
    private HttpHeaders createHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set(UploadApiConstants.HEADER_AUTHORIZATION,
                token);
        return headers;
    }

    @Override
    public CommonResponse<Object> uploadFile(MultipartFile file, String dist) {
        Map<String, Object> resultMap = new HashMap<>();
        try {
            if (file.isEmpty()) {
                log.error("文件名为空");
                return CommonResponse.fail(4068, "文件上次失败");
            }

            // 验证文件类型
            String originalFileName = file.getOriginalFilename();
            if (originalFileName != null && originalFileName.contains(".")) {
                String fileExt = originalFileName.substring(originalFileName.lastIndexOf(".") + 1).toLowerCase();

                // 检查禁止上传的文件类型
                if (FORBIDDEN_FILE_TYPES.contains(fileExt)) {
                    log.error("禁止上传危险文件类型: {}", fileExt);
                    return CommonResponse.fail(4069, "不允许上传可执行文件");
                }

                // 检查是否在白名单中
                if (!ALLOWED_FILE_TYPES.contains(fileExt)) {
                    log.error("文件类型不在允许范围内: {}", fileExt);
                    return CommonResponse.fail(4069, "文件类型不允许");
                }
            }

            String token = getToken();
            // 1. 上传文件获取路径
            UploadFileResponse uploadResponse = uploadOSSFile(file, token, dist);
            if (uploadResponse == null || !"0".equals(uploadResponse.getResult())) {
                invalidateToken();
                token = getToken();
                uploadResponse = uploadOSSFile(file, token, dist);
            }
            if (uploadResponse == null || !"0".equals(uploadResponse.getResult())) {
                String errorMsg = uploadResponse != null ? uploadResponse.getResultMessage() : "文件上传失败";
                log.error("文件上传失败: {}", errorMsg);
                return CommonResponse.fail(4068, "文件上次失败");
            }
            log.info("文件上传成功，返回结果: {}", uploadResponse);

            resultMap.put("url", uploadResponse.getUrl());
            log.info("获取查看链接成功，URL: {}", uploadResponse.getUrl());
            return CommonResponse.success(resultMap);

        } catch (Exception e) {
            log.error("上传并查看文件过程发生异常", e);
            return CommonResponse.fail(500, "操作失败");
        }
    }

    @Override
    public ViewFileResponse viewFile(String url) throws IOException {
        // 参数校验
        if (url == null || url.trim().isEmpty()) {
            log.warn("查看文件路径为空");
            return null;
        }

        // 校验路径是否有效（必须包含路径分隔符才是有效路径）
        String trimmedUrl = url.trim();
        if (!trimmedUrl.contains("/") && !trimmedUrl.contains("\\")) {
            log.warn("查看文件路径无效，不包含路径分隔符: {}", trimmedUrl);
            return null;
        }

        String token = getToken();
        HttpHeaders headers = createHeaders(token);
        // 查看接口使用JSON格式
        headers.setContentType(MediaType.APPLICATION_JSON);

        log.error("查看图片url路径:{}", url);

        Map<String, Object> body = new HashMap<>();
        body.put("path", url.trim());

        HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(body, headers);
        log.error("查看文件入参:{}", requestEntity);
        try {
            String rawResponse;
            try {
                // 禁用重试，直接调用
                rawResponse = retryUtil.execute(() -> {
                    ResponseEntity<String> response = restTemplate.exchange(
                            baseUrl + UploadApiConstants.VIEW_FILE_PATH,
                            HttpMethod.POST,
                            requestEntity,
                            String.class);
                    return response != null ? response.getBody() : null;
                }, 0, 0);
            } catch (Exception e) {
                throw new IOException("查看文件接口调用异常", e);
            }

            // 处理空响应
            if (rawResponse == null || rawResponse.trim().isEmpty()) {
                log.error("查看文件响应为空");
                return null;
            }

            log.info("查看文件原始响应: {}", rawResponse);

            //解析混合数组（只取第一个对象元素）
            JsonNode arrayNode = new ObjectMapper().readTree(rawResponse);
            if (!arrayNode.isArray()) {
                log.error("响应非数组格式: {}", rawResponse);
                return null;
            }

            ViewFileResponse viewResponse = null;
            for (JsonNode node : arrayNode) {
                if (node.isObject()) {
                    viewResponse = new ObjectMapper().treeToValue(node, ViewFileResponse.class);
                    // 取第一个有效对象，忽略其他元素（如数字200）
                    break;
                }
            }
            //结果校验
            if (viewResponse == null || !"0".equals(viewResponse.getResult())) {
                log.error("查看文件失败: 响应空或状态异常，响应: {}", rawResponse);
                return null;
            }
            return viewResponse;

        } catch (RestClientException e) {
            log.error("调用查看文件接口失败", e);
            throw new IOException("接口调用异常", e);
        } catch (Exception e) {
            log.error("解析查看文件响应失败", e);
            throw new IOException("响应解析异常", e);
        }

    }

    /**
     * 优化文件上传逻辑：使用multipart/form-data格式，解决流关闭问题
     */
    public UploadFileResponse uploadOSSFile(MultipartFile file, String token, String dist) throws IOException {
        // 1. 读取文件内容到字节数组（核心优化点：将文件内容缓存）
        byte[] fileContent = file.getBytes();
        String fileName = file.getOriginalFilename();

        validateBucketFormat(bucket);
        // 2. 创建multipart/form-data请求头
        HttpHeaders headers = createHeaders(token);
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        // 3. 构建多部分表单数据
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        // 添加文件参数（使用ByteArrayResource包装字节数组，确保流可多次读取）
        body.add("file", new ByteArrayResource(fileContent) {
            @Override
            public String getFilename() {
                // 必须重写文件名方法，否则服务端可能无法获取正确文件名
                return fileName;
            }
        });

        // 4. 获取原始文件名
        String originalFileName = file.getOriginalFilename();

        // 5. 提取文件扩展名（如.png、.txt）
        String fileExt = getFileExtension(originalFileName);

        // 6. 生成基于时间戳的唯一文件名（如20251013153045678.png）
        String uniqueFileName = generateTimeBasedFileName(fileExt);

        //判断是否又指定目录如果没有，则使用默认当前年月日
        if (ObjectUtil.isEmpty(dist)){
            dist = getCurrentDateStringWithoutSeparator();
        }

        body.add("bucketname", bucket);
        // 添加其他表单参数
        body.add("dist", dist +"/"+uniqueFileName);

        // 7. 构建请求实体
        HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);

        // 8. 发送文件上传请求（禁用重试）
        ResponseEntity<UploadFileResponse> response;
        try {
            response = retryUtil.execute(() -> restTemplate.postForEntity(
                    baseUrl + UploadApiConstants.UPLOAD_FILE,
                    requestEntity,
                    UploadFileResponse.class), 0, 0);
        } catch (Exception e) {
            throw new IOException("上传文件接口调用异常", e);
        }
        log.error("上传文件响应结果:{}", response);
        return response.getBody();
    }


    /**
     * 生成基于时间的文件名
     * @param fileExt 文件扩展名（带.）
     * @return 时间戳文件名（如20251013153045678.png）
     */
    private String generateTimeBasedFileName(String fileExt) {
        String timestamp = FILE_NAME_FORMATTER.format(new Date());
        return timestamp + fileExt;
    }

    /**
     * 提取文件扩展名
     * @param originalFileName 原始文件名
     * @return 带.的扩展名（如.png），默认返回.bin
     */
    private String getFileExtension(String originalFileName) {
        if (originalFileName == null || !originalFileName.contains(".")) {
            return ".bin"; // 默认扩展名
        }
        return originalFileName.substring(originalFileName.lastIndexOf("."));
    }

    private String getToken() {
        long now = System.currentTimeMillis();
        if (cachedToken == null || (now - tokenFetchedAt) > TOKEN_TTL_MS) {
            cachedToken = DrLogTokenUtil.login();
            tokenFetchedAt = now;
        }
        return cachedToken;
    }

    private void invalidateToken() {
        cachedToken = null;
        tokenFetchedAt = 0L;
    }

    // 在 UploadServiceImpl 中添加校验方法
    private void validateBucketFormat(String bucket) {
        // 正则表达式：只允许数字、字母和连字符，且长度在3-63之间
        String bucketPattern = "^[a-zA-Z0-9-]{3,63}$";
        if (bucket == null || !bucket.matches(bucketPattern)) {
            throw new IllegalArgumentException("Bucket格式非法，仅允许数字、字母和连字符(-)，长度3-63字符");
        }
    }

    /**
     * 获取当前年月日，格式为 yyyyMMdd（如 20251013）
     */
    public static String getCurrentDateStringWithoutSeparator() {
        LocalDate currentDate = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd");
        return currentDate.format(formatter);
    }
}
