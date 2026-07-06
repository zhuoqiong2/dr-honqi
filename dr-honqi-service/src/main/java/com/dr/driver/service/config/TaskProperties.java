package com.dr.driver.service.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 任务配置属性
 * 用于从配置文件中读取任务相关的配置参数
 */
@Data
@Component
@ConfigurationProperties(prefix = "task")
public class TaskProperties {

    /**
     * 线程池配置
     */
    private ThreadPoolConfig threadPool = new ThreadPoolConfig();

    /**
     * 重试配置
     */
    private RetryConfig retry = new RetryConfig();

    /**
     * 监控配置
     */
    private MonitorConfig monitor = new MonitorConfig();

    /**
     * 线程池配置
     */
    @Data
    public static class ThreadPoolConfig {
        /**
         * 核心线程数
         */
        private int coreSize = 5;

        /**
         * 最大线程数
         */
        private int maxSize = 20;

        /**
         * 队列容量
         */
        private int queueCapacity = 100;

        /**
         * 线程存活时间（秒）
         */
        private int keepAliveSeconds = 60;
    }

    /**
     * 重试配置
     */
    @Data
    public static class RetryConfig {
        /**
         * 默认重试次数
         */
        private int defaultCount = 1;

        /**
         * 最大重试次数
         */
        private int maxCount = 3;

        /**
         * 重试间隔（毫秒）
         */
        private long interval = 1000;
    }

    /**
     * 监控配置
     */
    @Data
    public static class MonitorConfig {
        /**
         * 任务超时阈值（毫秒）
         */
        private long timeoutThreshold = 60 * 1000;

        /**
         * 告警开关
         */
        private boolean alertEnabled = true;

        /**
         * 告警阈值（失败次数）
         */
        private int alertThreshold = 3;
    }

}
