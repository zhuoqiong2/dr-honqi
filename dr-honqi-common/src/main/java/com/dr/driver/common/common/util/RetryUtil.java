package com.dr.driver.common.common.util;

import com.dr.driver.common.common.constant.ApiConstant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 重试工具类（高可用核心）
 * 指数退避重试：重试间隔随次数递增，降低第三方服务压力
 */
@Slf4j
@Component
public class RetryUtil {

    /**
     * 执行重试逻辑
     */
    public <T> T execute(RetryCallback<T> callback) throws Exception {
        return execute(callback, ApiConstant.DEFAULT_RETRY_TIMES, ApiConstant.DEFAULT_RETRY_INTERVAL);
    }

    public <T> T execute(RetryCallback<T> callback, int retryTimes, long interval) throws Exception {
        int currentRetry = 0;
        while (true) {
            try {
                return callback.doExecute();
            } catch (Exception e) {
                currentRetry++;
                if (currentRetry > retryTimes) {
                    log.error("重试{}次后仍失败，放弃重试", retryTimes);
                    throw e;
                }
                // 指数退避：间隔 = 基础间隔 * 2^(重试次数-1)
                long sleepTime = interval * (1 << (currentRetry - 1));
                log.warn("第{}次调用失败，{}ms后重试，原因：{}", currentRetry, sleepTime, e.getMessage());
                try {
                    Thread.sleep(sleepTime);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("重试被中断", ie);
                }
            }
        }
    }

    // 重试回调接口
    @FunctionalInterface
    public interface RetryCallback<T> {
        T doExecute() throws Exception;
    }
}