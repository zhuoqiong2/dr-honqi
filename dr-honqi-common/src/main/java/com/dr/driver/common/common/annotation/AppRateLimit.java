package com.dr.driver.common.common.annotation;

import java.lang.annotation.*;

/**
 * 接口限流注解（标记需要限流的方法）
 */
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AppRateLimit {

    /**
     * 限流类型：ip-IP限流；user-用户ID限流；api-接口全局限流
     */
    String type() default "api";

    /**
     * 单位时间内最大请求数（默认100次）
     */
    int maxCount() default 100;

    /**
     * 时间周期（秒，默认60秒）
     */
    int period() default 60;
}
