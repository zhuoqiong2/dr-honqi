package com.dr.driver.common.common.dto.request.app;

import com.dr.driver.common.common.enums.ResultCodeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "App响应结果")
public class AppResult<T> {
    @Schema(description = "响应码")
    private int code;
    @Schema(description = "响应消息")
    private String message;
    @Schema(description = "响应数据")
    private T data;

    // 成功响应（带数据）
    public static <T> AppResult<T> success(T data) {
        AppResult<T> result = new AppResult<>();
        result.code = ResultCodeEnum.SUCCESS.getCode();
        result.message = ResultCodeEnum.SUCCESS.getMsg();
        result.data = data;
        return result;
    }

    // 成功响应（带数据+消息）
    public static <T> AppResult<T> success(T data, String message) {
        AppResult<T> result = new AppResult<>();
        result.code = ResultCodeEnum.SUCCESS.getCode();
        result.message = message;
        result.data = data;
        return result;
    }

    // 成功响应（无数据）
    public static <T> AppResult<T> success() {
        return success(null);
    }

    // 失败响应（自定义消息）
    public static <T> AppResult<T> fail(int code, String message) {
        AppResult<T> result = new AppResult<>();
        result.code = code;
        result.message = message;
        return result;
    }

    // 失败响应（使用枚举）
    public static <T> AppResult<T> fail(ResultCodeEnum resultCode) {
        return fail(resultCode.getCode(), resultCode.getMsg());
    }

    // 失败响应（使用枚举+自定义消息）
    public static <T> AppResult<T> fail(ResultCodeEnum resultCode, String message) {
        return fail(resultCode.getCode(), message);
    }
}
