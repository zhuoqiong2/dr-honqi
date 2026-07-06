package com.dr.driver.common.common.dto.request;

import lombok.Data;

/**
 * 查看文件请求参数
 * 用于接收上传文件后获取的路径
 */
@Data
public class ViewFileRequest {
    /**
     * 从uploadFile接口返回的文件路径（url）
     * 作为查看文件的入参
     */
    private String path;
}
