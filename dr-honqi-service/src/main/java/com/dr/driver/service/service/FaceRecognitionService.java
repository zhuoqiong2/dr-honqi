package com.dr.driver.service.service;

import java.io.InputStream;
import java.util.Map;

/**
 * 人脸识别服务接口
 */
public interface FaceRecognitionService {
    
    /**
     * 注册人脸
     * @param userId 用户ID
     * @param imageBytes 人脸图像字节数组
     * @return 是否注册成功
     */
    boolean registerFace(Long userId, byte[] imageBytes);
    
    /**
     * 注册人脸
     * @param userId 用户ID
     * @param inputStream 人脸图像输入流
     * @param imageType 图像类型
     * @return 是否注册成功
     */
    boolean registerFace(Long userId, InputStream inputStream, String imageType);
    
    /**
     * 识别人脸
     * @param imageBytes 人脸图像字节数组
     * @return 识别结果，包含用户ID和置信度
     */
    Map<String, Object> recognizeFace(byte[] imageBytes);
    
    /**
     * 人脸登录
     * @param inputStream 人脸图像输入流
     * @param imageType 图像类型
     * @return 登录结果，包含用户信息和token
     */
    Object faceLogin(InputStream inputStream, String imageType);
    
    /**
     * 人脸登录（带IP参数）
     * @param inputStream 人脸图像输入流
     * @param imageType 图像类型
     * @param ip 用户IP地址
     * @return 登录结果，包含用户信息和token
     */
    Object faceLogin(InputStream inputStream, String imageType, String ip);
    
    /**
     * 更新人脸信息
     * @param userId 用户ID
     * @param imageBytes 人脸图像字节数组
     * @return 是否更新成功
     */
    boolean updateFace(Long userId, byte[] imageBytes);
    
    /**
     * 更新人脸信息
     * @param userId 用户ID
     * @param inputStream 人脸图像输入流
     * @param imageType 图像类型
     * @return 是否更新成功
     */
    boolean updateFace(Long userId, InputStream inputStream, String imageType);
    
    /**
     * 人脸对比认证
     * @param userId 用户ID
     * @param imageBytes 当前人脸图像字节数组
     * @return 对比结果，包含是否匹配和置信度
     */
    Map<String, Object> verifyFace(Long userId, byte[] imageBytes);
    
    /**
     * 人脸对比认证
     * @param userId 用户ID
     * @param inputStream 当前人脸图像输入流
     * @param imageType 图像类型
     * @return 对比结果，包含是否匹配和置信度
     */
    Map<String, Object> verifyFace(Long userId, InputStream inputStream, String imageType);
    
//    /**
//     * 初始化服务
//     */
//    void init();
//
//    /**
//     * 关闭服务
//     */
//    void close();
}

