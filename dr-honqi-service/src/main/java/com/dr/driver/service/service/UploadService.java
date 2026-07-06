package com.dr.driver.service.service;

import com.dr.driver.common.common.dto.response.ViewFileResponse;
import com.dr.driver.common.clients.CommonResponse;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface UploadService {

    /**
     * 上传文件到对象存储
     */
    CommonResponse<Object> uploadFile(MultipartFile file, String dist);

    /**
     * 根据url查看文件
     * @param url
     * @return
     */
    ViewFileResponse viewFile(String url) throws IOException;
}
