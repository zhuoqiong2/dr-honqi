package com.dr.driver.common.common.exception;

import com.dr.driver.common.common.enums.ResultCodeEnum;

public class TokenInvalidException extends BusinessException {
    public TokenInvalidException() {
        super(ResultCodeEnum.TOKEN_INVALID);
    }
}
