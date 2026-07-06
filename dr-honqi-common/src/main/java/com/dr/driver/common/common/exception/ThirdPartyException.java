package com.dr.driver.common.common.exception;

import com.dr.driver.common.common.exception.BaseException;
import com.dr.driver.common.common.enums.ExceptionTypeEnum;

public class ThirdPartyException extends BaseException {
    public ThirdPartyException(String message) {
        super(ExceptionTypeEnum.THIRD_PARTY_EXCEPTION, message);
    }

    public ThirdPartyException(String message, Throwable cause) {
        super(ExceptionTypeEnum.THIRD_PARTY_EXCEPTION, message, cause);
    }
}
