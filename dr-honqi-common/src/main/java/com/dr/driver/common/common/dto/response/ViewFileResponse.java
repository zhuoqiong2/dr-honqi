package com.dr.driver.common.common.dto.response;

import io.swagger.v3.oas.models.responses.ApiResponse;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 查看文件响应结果
 * 包含临时下载链接
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ViewFileResponse extends ApiResponse {
    /**
     * 状态码：0-成功
     */
    private String result;

    /**
     * 有效期1小时的临时下载链接
     */
    private String url;

    /**
     * 操作结果描述
     */
    private String resultMessage;
}
