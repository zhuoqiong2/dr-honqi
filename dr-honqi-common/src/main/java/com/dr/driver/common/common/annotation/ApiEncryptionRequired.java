package com.dr.driver.common.common.annotation;

import java.lang.annotation.*;

/**
 * API加密验证注解
 * 标记需要进行加密验证的API接口
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface ApiEncryptionRequired {
}
