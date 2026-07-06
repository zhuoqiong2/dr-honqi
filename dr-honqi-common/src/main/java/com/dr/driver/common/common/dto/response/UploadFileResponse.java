package com.dr.driver.common.common.dto.response;

import io.swagger.v3.oas.models.responses.ApiResponse;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 上传文件响应
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class UploadFileResponse extends ApiResponse {

    /**
     * 用户/会话的认证标识
     */
    private String authId;

    /**
     * 上传文件格式的扩展名
     */
    private String fileType;

    /**
     * 云存储中上传文件的直接访问地址
     */
    private String url;

    /**
     * 状态码
     */
    private String result;

    /**
     * 返回结果
     */
    private String resultMessage;
}
