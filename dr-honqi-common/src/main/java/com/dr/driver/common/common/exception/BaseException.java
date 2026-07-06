package com.dr.driver.common.common.exception;
import com.dr.driver.common.common.enums.ExceptionTypeEnum;
import lombok.Getter;

/**
 * 统一异常父类
 */
@Getter
public class BaseException extends RuntimeException {
    private final int code;
    private final ExceptionTypeEnum type;

    public BaseException(ExceptionTypeEnum type, String message) {
        super(message);
        this.code = type.getCode();
        this.type = type;
    }

    public BaseException(ExceptionTypeEnum type, String message, Throwable cause) {
        super(message, cause);
        this.code = type.getCode();
        this.type = type;
    }
}
