package com.dr.driver.service.service.impl;

import com.dr.driver.common.common.context.AppUserContext;
import com.dr.driver.service.service.FaceRecognitionService;
import lombok.extern.slf4j.Slf4j;
import org.opencv.core.*;
import org.opencv.face.FaceRecognizer;
import org.opencv.face.LBPHFaceRecognizer;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;
import org.opencv.objdetect.CascadeClassifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

/**
 * 人脸识别服务实现
 * 使用OpenCV的LBPHFaceRecognizer实现
 */
@Slf4j
@Service
public class FaceRecognitionServiceImpl implements FaceRecognitionService {

    private static final String CASCADE_FILE_NAME = "haarcascade_frontalface_default.xml";
    private static final String MODEL_FILE_PATH = "face_recognition_model.yml";
    private static final String DATA_DIR = "face_data";

    private CascadeClassifier faceDetector;
    private FaceRecognizer faceRecognizer;
    private Map<Integer, String> labelToUserIdMap;
    private Map<String, Integer> userIdToLabelMap;
    private int nextLabel;
    private boolean opencvLoaded = false;

//    @PostConstruct
//    @Override
//    public void init() {
//        try {
//            // 加载OpenCV库
//            System.loadLibrary(Core.NATIVE_LIBRARY_NAME);
//            opencvLoaded = true;
//            log.info("OpenCV库加载成功");
//
//            // 初始化人脸检测器
//            String cascadePath = getCascadeFilePath();
//            faceDetector = new CascadeClassifier(cascadePath);
//            if (faceDetector.empty()) {
//                log.error("级联分类器加载失败");
//                throw new RuntimeException("级联分类器加载失败");
//            }
//
//            // 初始化LBPH人脸识别器
//            faceRecognizer = LBPHFaceRecognizer.create();
//
//            // 初始化标签映射
//            labelToUserIdMap = new HashMap<>();
//            userIdToLabelMap = new HashMap<>();
//            nextLabel = 0;
//
//            // 加载已有的模型和数据
//            loadModel();
//            loadUserData();
//
//            log.info("人脸识别服务初始化成功");
//        } catch (Throwable e) {
//            log.error("人脸识别服务初始化失败", e);
//            log.warn("由于初始化失败，人脸识别服务已禁用");
//            // 不抛出异常，允许应用启动
//        }
//    }
//
//    @PreDestroy
//    @Override
//    public void close() {
//        if (!opencvLoaded) {
//            log.info("人脸识别服务未初始化，跳过关闭");
//            return;
//        }
//
//        try {
//            // 保存模型
//            saveModel();
//            log.info("人脸识别服务已关闭");
//        } catch (Exception e) {
//            log.error("关闭人脸识别服务失败", e);
//        }
//    }

    @Override
    public boolean registerFace(Long userId, byte[] imageBytes) {
        if (!opencvLoaded) {
            log.error("OpenCV库未加载，人脸注册功能已禁用");
            return false;
        }

        try {
            // 读取图像
            Mat image = Imgcodecs.imdecode(new MatOfByte(imageBytes), Imgcodecs.IMREAD_COLOR);
            if (image.empty()) {
                log.error("图片解码失败");
                return false;
            }

            // 检测人脸
            MatOfRect faceDetections = new MatOfRect();
            faceDetector.detectMultiScale(image, faceDetections, 1.1, 3, 0, new Size(30, 30), new Size());

            Rect[] rects = faceDetections.toArray();
            if (rects.length == 0) {
                log.warn("图片中未检测到人脸，用户ID: {}", userId);
                return false;
            }

            // 提取第一个人脸
            Rect faceRect = rects[0];
            Mat faceMat = new Mat(image, faceRect);

            // 预处理图像
            Mat processedFace = preprocessFace(faceMat);

            // 分配标签
            int label;
            String userIdStr = String.valueOf(userId);
            if (userIdToLabelMap.containsKey(userIdStr)) {
                label = userIdToLabelMap.get(userIdStr);
            } else {
                label = nextLabel++;
                userIdToLabelMap.put(userIdStr, label);
                labelToUserIdMap.put(label, userIdStr);
            }

            // 训练模型
            // 注意：这里简化了训练过程，实际应用中可能需要多个样本
            List<Mat> images = new ArrayList<>();
            List<Integer> labels = new ArrayList<>();

            // 加载现有数据
            for (Map.Entry<String, Integer> entry : userIdToLabelMap.entrySet()) {
                String existingUserId = entry.getKey();
                int existingLabel = entry.getValue();
                Path userImagePath = Paths.get(DATA_DIR, existingUserId + ".jpg");
                if (Files.exists(userImagePath)) {
                    Mat existingImage = Imgcodecs.imread(userImagePath.toString());
                    if (!existingImage.empty()) {
                        MatOfRect existingFaceDetections = new MatOfRect();
                        faceDetector.detectMultiScale(existingImage, existingFaceDetections, 1.1, 3, 0, new Size(30, 30), new Size());
                        Rect[] existingRects = existingFaceDetections.toArray();
                        if (existingRects.length > 0) {
                            Mat existingFace = new Mat(existingImage, existingRects[0]);
                            images.add(preprocessFace(existingFace));
                            labels.add(existingLabel);
                        }
                    }
                }
            }

            // 添加新数据
            images.add(processedFace);
            labels.add(label);

            // 训练模型
            faceRecognizer.train(images, new MatOfInt(labels.stream().mapToInt(i -> i).toArray()));

            // 保存图像
            saveUserImage(userIdStr, imageBytes);

            // 保存模型和用户数据
            saveModel();
            saveUserData();

            log.info("人脸注册成功，用户ID: {}", userId);
            return true;
        } catch (Exception e) {
            log.error("人脸注册失败，用户ID: {}", userId, e);
            return false;
        }
    }

    @Override
    public boolean registerFace(Long userId, InputStream inputStream, String imageType) {
        if (!opencvLoaded) {
            log.error("OpenCV库未加载，人脸注册功能已禁用");
            return false;
        }

        Long currentUserId = null;
        try {
            // 从token中获取当前用户ID
            currentUserId = com.dr.driver.common.common.context.AppUserContext.getCurrentUserId();
            if (currentUserId == null) {
                log.warn("未找到当前用户信息");
                return false;
            }

            // 将InputStream转换为byte数组
            byte[] imageBytes = inputStreamToByteArray(inputStream);
            // 调用已有的registerFace方法
            return registerFace(currentUserId, imageBytes);
        } catch (Exception e) {
            log.error("人脸注册失败，用户ID: {}", currentUserId, e);
            return false;
        }
    }

    @Override
    public Map<String, Object> recognizeFace(byte[] imageBytes) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);

        if (!opencvLoaded) {
            log.error("OpenCV库未加载，人脸识别功能已禁用");
            result.put("error", "人脸识别服务不可用");
            return result;
        }

        try {
            // 读取图像
            Mat image = Imgcodecs.imdecode(new MatOfByte(imageBytes), Imgcodecs.IMREAD_COLOR);
            if (image.empty()) {
                log.error("图片解码失败");
                result.put("error", "图片解码失败");
                return result;
            }

            // 检测人脸
            MatOfRect faceDetections = new MatOfRect();
            faceDetector.detectMultiScale(image, faceDetections, 1.1, 3, 0, new Size(30, 30), new Size());

            Rect[] rects = faceDetections.toArray();
            if (rects.length == 0) {
                log.warn("图片中未检测到人脸");
                result.put("error", "未检测到人脸");
                return result;
            }

            // 提取第一个人脸
            Rect faceRect = rects[0];
            Mat faceMat = new Mat(image, faceRect);

            // 预处理图像
            Mat processedFace = preprocessFace(faceMat);

            // 预测
            int[] label = new int[1];
            double[] confidence = new double[1];
            faceRecognizer.predict(processedFace, label, confidence);

            // 转换为用户ID
            String userId = labelToUserIdMap.get(label[0]);
            if (userId != null) {
                result.put("success", true);
                result.put("userId", userId);
                result.put("confidence", 1.0 - (confidence[0] / 100.0)); // 转换为0-1之间的置信度
                log.info("人脸识别成功，用户ID: {}, 置信度: {}", userId, result.get("confidence"));
            } else {
                result.put("error", "人脸识别失败");
                log.warn("未识别到人脸");
            }

            return result;
        } catch (Exception e) {
            log.error("人脸识别异常", e);
            result.put("error", "人脸识别异常");
            return result;
        }
    }

    @Override
    public Object faceLogin(InputStream inputStream, String imageType) {
        if (!opencvLoaded) {
            log.error("OpenCV库未加载，人脸登录功能已禁用");
            return null;
        }

        try {
            // 将InputStream转换为byte数组
            byte[] imageBytes = inputStreamToByteArray(inputStream);
            // 调用人脸识别方法
            Map<String, Object> recognitionResult = recognizeFace(imageBytes);

            if ((boolean) recognitionResult.get("success")) {
                // 构建登录结果
                Map<String, Object> loginResult = new HashMap<>();
                loginResult.put("userId", recognitionResult.get("userId"));
                loginResult.put("confidence", recognitionResult.get("confidence"));
                // 实际应用中，这里应该生成token并返回
                // loginResult.put("token", generateToken((String) recognitionResult.get("userId")));
                return loginResult;
            } else {
                log.warn("人脸登录失败: {}", recognitionResult.get("error"));
                return null;
            }
        } catch (Exception e) {
            log.error("人脸登录异常", e);
            return null;
        }
    }

    @Override
    public Object faceLogin(InputStream inputStream, String imageType, String ip) {
        // 调用不带IP参数的方法
        return faceLogin(inputStream, imageType);
    }

    @Override
    public boolean updateFace(Long userId, byte[] imageBytes) {
        if (!opencvLoaded) {
            log.error("OpenCV库未加载，人脸更新功能已禁用");
            return false;
        }

        try {
            // 从token中获取当前用户ID
            Long currentUserId = com.dr.driver.common.common.context.AppUserContext.getCurrentUserId();
            if (currentUserId == null) {
                log.warn("未找到当前用户信息");
                return false;
            }

            // 读取图像
            Mat image = Imgcodecs.imdecode(new MatOfByte(imageBytes), Imgcodecs.IMREAD_COLOR);
            if (image.empty()) {
                log.error("图片解码失败");
                return false;
            }

            // 检测人脸
            MatOfRect faceDetections = new MatOfRect();
            faceDetector.detectMultiScale(image, faceDetections, 1.1, 3, 0, new Size(30, 30), new Size());

            Rect[] rects = faceDetections.toArray();
            if (rects.length == 0) {
                log.warn("图片中未检测到人脸，用户ID: {}", currentUserId);
                return false;
            }

            // 提取第一个人脸
            Rect faceRect = rects[0];
            Mat faceMat = new Mat(image, faceRect);

            // 预处理图像
            Mat processedFace = preprocessFace(faceMat);

            // 分配标签
            int label;
            String userIdStr = String.valueOf(currentUserId);
            if (userIdToLabelMap.containsKey(userIdStr)) {
                label = userIdToLabelMap.get(userIdStr);
            } else {
                label = nextLabel++;
                userIdToLabelMap.put(userIdStr, label);
                labelToUserIdMap.put(label, userIdStr);
            }

            // 训练模型
            // 注意：这里简化了训练过程，实际应用中可能需要多个样本
            List<Mat> images = new ArrayList<>();
            List<Integer> labels = new ArrayList<>();

            // 加载现有数据
            for (Map.Entry<String, Integer> entry : userIdToLabelMap.entrySet()) {
                String existingUserId = entry.getKey();
                int existingLabel = entry.getValue();
                Path userImagePath = Paths.get(DATA_DIR, existingUserId + ".jpg");
                if (Files.exists(userImagePath)) {
                    Mat existingImage = Imgcodecs.imread(userImagePath.toString());
                    if (!existingImage.empty()) {
                        MatOfRect existingFaceDetections = new MatOfRect();
                        faceDetector.detectMultiScale(existingImage, existingFaceDetections, 1.1, 3, 0, new Size(30, 30), new Size());
                        Rect[] existingRects = existingFaceDetections.toArray();
                        if (existingRects.length > 0) {
                            Mat existingFace = new Mat(existingImage, existingRects[0]);
                            images.add(preprocessFace(existingFace));
                            labels.add(existingLabel);
                        }
                    }
                }
            }

            // 添加新数据
            images.add(processedFace);
            labels.add(label);

            // 训练模型
            faceRecognizer.train(images, new MatOfInt(labels.stream().mapToInt(i -> i).toArray()));

            // 保存图像
            saveUserImage(userIdStr, imageBytes);

            // 保存模型和用户数据
            saveModel();
            saveUserData();

            log.info("人脸更新成功，用户ID: {}", currentUserId);
            return true;
        } catch (Exception e) {
            log.error("人脸更新失败，用户ID: {}", userId, e);
            return false;
        }
    }

    @Override
    public boolean updateFace(Long userId, InputStream inputStream, String imageType) {
        if (!opencvLoaded) {
            log.error("OpenCV库未加载，人脸更新功能已禁用");
            return false;
        }

        Long currentUserId = null;
        try {
            // 从token中获取当前用户ID
            currentUserId = com.dr.driver.common.common.context.AppUserContext.getCurrentUserId();
            if (currentUserId == null) {
                log.warn("未找到当前用户信息");
                return false;
            }

            // 将InputStream转换为byte数组
            byte[] imageBytes = inputStreamToByteArray(inputStream);
            // 调用已有的updateFace方法
            return updateFace(currentUserId, imageBytes);
        } catch (Exception e) {
            log.error("人脸更新失败，用户ID: {}", currentUserId, e);
            return false;
        }
    }

    /**
     * 将InputStream转换为byte数组
     */
    private byte[] inputStreamToByteArray(InputStream inputStream) throws IOException {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }
            return outputStream.toByteArray();
        }
    }

    /**
     * 预处理人脸图像
     */
    private Mat preprocessFace(Mat faceMat) {
        // 转换为灰度图
        Mat grayMat = new Mat();
        Imgproc.cvtColor(faceMat, grayMat, Imgproc.COLOR_BGR2GRAY);

        // 调整大小
        Mat resizedMat = new Mat();
        Imgproc.resize(grayMat, resizedMat, new Size(100, 100));

        return resizedMat;
    }

    /**
     * 获取级联分类器文件路径
     */
    private String getCascadeFilePath() throws IOException {
        // 尝试从资源目录加载
        InputStream is = getClass().getClassLoader().getResourceAsStream(CASCADE_FILE_NAME);
        if (is != null) {
            // 复制到临时文件
            File tempFile = File.createTempFile("cascade", ".xml");
            try (OutputStream os = new FileOutputStream(tempFile)) {
                byte[] buffer = new byte[1024];
                int bytesRead;
                while ((bytesRead = is.read(buffer)) != -1) {
                    os.write(buffer, 0, bytesRead);
                }
            }
            tempFile.deleteOnExit();
            return tempFile.getAbsolutePath();
        }

        // 尝试从当前目录加载
        File cascadeFile = new File(CASCADE_FILE_NAME);
        if (cascadeFile.exists()) {
            return cascadeFile.getAbsolutePath();
        }

        // 尝试从系统目录加载
        String[] possiblePaths = {
                "/usr/share/opencv4/haarcascades/" + CASCADE_FILE_NAME,
                "/usr/local/share/opencv4/haarcascades/" + CASCADE_FILE_NAME,
                "C:/opencv/build/etc/haarcascades/" + CASCADE_FILE_NAME
        };

        for (String path : possiblePaths) {
            File file = new File(path);
            if (file.exists()) {
                return file.getAbsolutePath();
            }
        }

        throw new IOException("级联分类器文件未找到");
    }

    /**
     * 保存用户图像
     */
    private void saveUserImage(String userId, byte[] imageBytes) throws IOException {
        // 创建数据目录
        File dataDir = new File(DATA_DIR);
        if (!dataDir.exists()) {
            dataDir.mkdirs();
        }

        // 保存图像
        Path imagePath = Paths.get(DATA_DIR, userId + ".jpg");
        Files.write(imagePath, imageBytes);
    }

    /**
     * 加载用户数据
     */
    private void loadUserData() {
        try {
            File dataDir = new File(DATA_DIR);
            if (dataDir.exists()) {
                File[] files = dataDir.listFiles((dir, name) -> name.endsWith(".jpg"));
                if (files != null) {
                    for (File file : files) {
                        String userId = file.getName().replace(".jpg", "");
                        if (!userIdToLabelMap.containsKey(userId)) {
                            int label = nextLabel++;
                            userIdToLabelMap.put(userId, label);
                            labelToUserIdMap.put(label, userId);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("加载用户数据失败", e);
        }
    }

    /**
     * 保存用户数据
     */
    private void saveUserData() {
        // 实际应用中可能需要保存标签映射到文件
        // 这里简化处理，仅保存在内存中
    }

    /**
     * 加载模型
     */
    private void loadModel() {
        try {
            File modelFile = new File(MODEL_FILE_PATH);
            if (modelFile.exists()) {
                faceRecognizer.read(MODEL_FILE_PATH);
                log.info("模型加载成功");
            }
        } catch (Exception e) {
            log.warn("模型加载失败，将创建新模型", e);
        }
    }

    /**
     * 保存模型
     */
    private void saveModel() {
        try {
            faceRecognizer.save(MODEL_FILE_PATH);
            log.info("模型保存成功");
        } catch (Exception e) {
            log.error("模型保存失败", e);
        }
    }

    @Override
    public Map<String, Object> verifyFace(Long userId, byte[] imageBytes) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);

        if (!opencvLoaded) {
            log.error("OpenCV库未加载，人脸验证功能已禁用");
            result.put("error", "人脸验证服务不可用");
            return result;
        }

        try {
            // 从token中获取当前用户ID
            Long currentUserId = AppUserContext.getCurrentUserId();
            if (currentUserId == null) {
                log.warn("未找到当前用户信息");
                result.put("error", "未找到当前用户信息");
                return result;
            }

            // 读取图像
            Mat image = Imgcodecs.imdecode(new MatOfByte(imageBytes), Imgcodecs.IMREAD_COLOR);
            if (image.empty()) {
                log.error("图片解码失败");
                result.put("error", "图片解码失败");
                return result;
            }

            // 检测人脸
            MatOfRect faceDetections = new MatOfRect();
            faceDetector.detectMultiScale(image, faceDetections, 1.1, 3, 0, new Size(30, 30), new Size());

            Rect[] rects = faceDetections.toArray();
            if (rects.length == 0) {
                log.warn("图片中未检测到人脸");
                result.put("error", "未检测到人脸");
                return result;
            }

            // 提取第一个人脸
            Rect faceRect = rects[0];
            Mat faceMat = new Mat(image, faceRect);

            // 预处理图像
            Mat processedFace = preprocessFace(faceMat);

            // 预测
            int[] label = new int[1];
            double[] confidence = new double[1];
            faceRecognizer.predict(processedFace, label, confidence);

            // 转换为用户ID
            String recognizedUserId = labelToUserIdMap.get(label[0]);
            String currentUserIdStr = String.valueOf(currentUserId);
            if (recognizedUserId != null && recognizedUserId.equals(currentUserIdStr)) {
                double confidenceValue = 1.0 - (confidence[0] / 100.0); // 转换为0-1之间的置信度
                result.put("success", true);
                result.put("confidence", confidenceValue);
                result.put("userId", currentUserIdStr);
                log.info("人脸验证成功，用户ID: {}, 置信度: {}", currentUserId, confidenceValue);
            } else {
                result.put("error", "人脸验证失败");
                log.warn("人脸验证失败，用户ID: {}", currentUserId);
            }

            return result;
        } catch (Exception e) {
            log.error("人脸验证异常", e);
            result.put("error", "人脸验证异常");
            return result;
        }
    }

    @Override
    public Map<String, Object> verifyFace(Long userId, InputStream inputStream, String imageType) {
        if (!opencvLoaded) {
            log.error("OpenCV库未加载，人脸验证功能已禁用");
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("error", "人脸验证服务不可用");
            return result;
        }

        Long currentUserId = null;
        try {
            // 从token中获取当前用户ID
            currentUserId = com.dr.driver.common.common.context.AppUserContext.getCurrentUserId();
            if (currentUserId == null) {
                log.warn("未找到当前用户信息");
                Map<String, Object> result = new HashMap<>();
                result.put("success", false);
                result.put("error", "未找到当前用户信息");
                return result;
            }

            // 将InputStream转换为byte数组
            byte[] imageBytes = inputStreamToByteArray(inputStream);
            // 调用已有的verifyFace方法
            return verifyFace(currentUserId, imageBytes);
        } catch (Exception e) {
            log.error("人脸验证异常", e);
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("error", "人脸验证异常");
            return result;
        }
    }
}
