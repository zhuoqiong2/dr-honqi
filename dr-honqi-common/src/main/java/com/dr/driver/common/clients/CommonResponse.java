package com.dr.driver.common.clients;

import com.dr.driver.common.common.constant.ApiConstant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 通用返回结果模型（所有接口统一返回）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommonResponse<T> implements Serializable {
    private int code;
    private String msg;
    private T data;

    public static <T> CommonResponse<T> success(T data) {
        return CommonResponse.<T>builder()
                .code(ApiConstant.SUCCESS_CODE)
                .msg("操作成功")
                .data(data)
                .build();
    }

    public static <T> CommonResponse<T> fail(int code, String msg) {
        return CommonResponse.<T>builder()
                .code(code)
                .msg(msg)
                .data(null)
                .build();
    }

    public static <T> CommonResponse<T> fail(String msg) {
        return CommonResponse.<T>builder()
                .code(ApiConstant.FAIL_CODE)
                .msg(msg)
                .data(null)
                .build();
    }

    public boolean isSuccess() {
        return code == ApiConstant.SUCCESS_CODE;
    }
}
