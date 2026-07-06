package com.dr.driver.common.common.constant;

/**
 * 接口核心常量类
 */
public class ApiConstant {
    // ========== 缓存常量 ==========
    public static final String CACHE_PREFIX_TOKEN = "thirdparty:token:";
    public static final long CACHE_TOKEN_EXPIRE = 7200; // 令牌缓存2小时
    public static final long CACHE_DATA_EXPIRE = 300;   // 数据缓存5分钟

    // ========== 重试配置 ==========
    public static final int DEFAULT_RETRY_TIMES = 3;    // 默认重试3次
    public static final long DEFAULT_RETRY_INTERVAL = 2000; // 重试间隔2秒

    // ========== 日期格式 ==========
    public static final String DATE_FORMAT = "yyyy-MM-dd HH:mm:ss";
    public static final int MAX_QUERY_DAYS = 30;        // 最大查询30天

    // ========== 响应状态 ==========
    public static final int SUCCESS_CODE = 1;
    public static final int FAIL_CODE = 0;

    // ========== 默认参数值 ==========
    public static final String DEFAULT_TOKEN_PARAM = "test";
}
