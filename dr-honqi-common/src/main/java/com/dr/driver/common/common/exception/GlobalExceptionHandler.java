package com.dr.driver.common.common.exception;

import com.dr.driver.common.common.dto.request.app.AppResult;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MultipartException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @Value("${spring.profiles.active:}")
    private String activeProfile;

    // 处理业务异常
    @ExceptionHandler(BusinessException.class)
    public AppResult<Void> handleBusinessException(BusinessException e) {
        log.error("业务异常: {}", e.getMessage());
        return AppResult.fail(e.getCode(), e.getMessage());
    }

    // 处理参数校验异常
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public AppResult<Void> handleMethodArgumentNotValidException(MethodArgumentNotValidException e) {
        BindingResult bindingResult = e.getBindingResult();
        FieldError fieldError = bindingResult.getFieldError();
        String msg = fieldError != null ? fieldError.getDefaultMessage() : "参数校验失败";
        log.error("参数校验异常: {}", msg);
        return AppResult.fail(ResultCodeEnum.PARAM_ERROR.getCode(), msg);
    }

    // 处理文件上传异常
    @ExceptionHandler(MultipartException.class)
    public AppResult<Void> handleMultipartException(MultipartException e) {
        log.error("文件上传异常: {}", e.getMessage());
        return AppResult.fail(ResultCodeEnum.PARAM_ERROR.getCode(), "文件上传失败，请检查请求格式是否正确");
    }

    // 处理系统异常
    @ExceptionHandler(Exception.class)
    public AppResult<Void> handleException(Exception e) {
        log.error("系统异常: ", e);
        // 根据环境返回不同详细程度的错误信息
        if (isProductionEnvironment()) {
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR);
        } else {
            // 开发环境返回详细错误信息
            String errorMsg = e.getMessage() != null ? e.getMessage() : "系统内部错误";
            return AppResult.fail(ResultCodeEnum.SYSTEM_ERROR.getCode(), errorMsg);
        }
    }

    /**
     * 判断是否为生产环境
     * @return 是否为生产环境
     */
    private boolean isProductionEnvironment() {
        return "prod".equals(activeProfile) || activeProfile.contains("prod");
    }
}
