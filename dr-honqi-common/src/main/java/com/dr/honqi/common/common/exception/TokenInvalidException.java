package com.dr.honqi.common.common.exception;

import com.dr.honqi.common.common.enums.ResultCodeEnum;

public class TokenInvalidException extends BusinessException {
    public TokenInvalidException() {
        super(ResultCodeEnum.TOKEN_INVALID);
    }
}
