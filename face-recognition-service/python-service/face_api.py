# ============================================
# 人脸比对服务 API（生产级 · 最终优化版）
# - 全中文注释 + 英文命名
# - 防 DoS、防崩溃、可追踪、可维护
# ============================================

import uuid
import os
from flask import Flask, request, jsonify, g
import face_recognition
import numpy as np
import base64
import io
from PIL import Image
import logging

# ======================
# 配置常量（便于未来配置化）
# ======================

# 图像大小限制：20MB
MAX_IMAGE_SIZE_BYTES = 20 * 1024 * 1024

# 比对模式阈值（集中管理）
BASIC_MODE_THRESHOLDS = {
    "cosine": 0.70,
    "euclidean": 0.50,
    "manhattan": 60.0,
    "total_score": 60.0
}

SECURE_MODE_THRESHOLDS = {
    "cosine": 0.75,
    "euclidean": 0.35,
    "manhattan": 55.0,
    "total_score": 60.0
}

# ======================
# 日志配置
# ======================

logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s - %(levelname)s - %(message)s',
    encoding='utf-8'
)

class RequestIDFilter(logging.Filter):
    def filter(self, record):
        record.request_id = getattr(g, 'request_id', 'main')
        return True

logger = logging.getLogger(__name__)
logger.addFilter(RequestIDFilter())

# ======================
# Flask 应用初始化
# ======================

app = Flask(__name__)

@app.before_request
def before_request():
    """为每个请求生成唯一 ID，用于日志追踪"""
    g.request_id = str(uuid.uuid4())
    token_required = os.environ.get("API_TOKEN")
    if token_required:
        header_token = request.headers.get("X-Api-Token")
        if not header_token or header_token != token_required:
            return jsonify({"success": False, "error": "未授权访问"}), 401

# ======================
# 工具函数
# ======================

def decode_base64_image(b64_str):
    """
    解码 Base64 图像，支持 data URL 前缀。
    自动压缩超大图片（>3MB）以加快处理速度。
    """
    if b64_str.startswith("data:"):
        b64_str = b64_str.split(",", 1)[1]

    # 快速预检：Base64 长度 ≈ 原始大小 * 4/3
    if len(b64_str) > MAX_IMAGE_SIZE_BYTES * 4 // 3:
        raise ValueError("图像过大，超过 20MB 限制")

    try:
        image_data = base64.b64decode(b64_str)
    except Exception as e:
        raise ValueError("无效的 Base64 字符串")

    if len(image_data) > MAX_IMAGE_SIZE_BYTES:
        raise ValueError("图像过大，超过 20MB 限制")

    try:
        image = Image.open(io.BytesIO(image_data)).convert("RGB")

        # 自动压缩超大图片（加快处理）- 限制最大边长为640
        w, h = image.size
        if max(h, w) > 640:
            ratio = 640 / max(h, w)
            new_w, new_h = int(w * ratio), int(h * ratio)
            image = image.resize((new_w, new_h), Image.LANCZOS)
            img_array = np.array(image)
            # 转为PIL再转回numpy（确保格式正确）
            image = Image.fromarray(img_array)
            logger.info(f"图片已自动压缩: {w}x{h} -> {new_w}x{new_h}")

        return np.array(image)
    except Exception as e:
        raise ValueError(f"无法解析图像数据: {str(e)}")


def cosine_similarity(vec1, vec2):
    dot_product = np.dot(vec1, vec2)
    norm1 = np.linalg.norm(vec1)
    norm2 = np.linalg.norm(vec2)
    if norm1 == 0 or norm2 == 0:
        return 0.0
    return float(dot_product / (norm1 * norm2))


def euclidean_distance(vec1, vec2):
    return float(np.linalg.norm(vec1 - vec2))


def manhattan_distance(vec1, vec2):
    return float(np.sum(np.abs(vec1 - vec2)))


def comprehensive_similarity(vec1, vec2, mode="secure"):
    cosine_sim = cosine_similarity(vec1, vec2)
    euclidean_dist = euclidean_distance(vec1, vec2)
    manhattan_dist = manhattan_distance(vec1, vec2)

    if mode == "basic":
        thresh = BASIC_MODE_THRESHOLDS
    else:
        thresh = SECURE_MODE_THRESHOLDS

    cosine_score = cosine_sim * 50
    euclidean_score = max(0.0, 30.0 - euclidean_dist * 50)
    manhattan_score = max(0.0, 20.0 - manhattan_dist * 0.3)
    total_score = cosine_score + euclidean_score + manhattan_score

    is_match = (
        cosine_sim >= thresh["cosine"] and
        euclidean_dist <= thresh["euclidean"] and
        manhattan_dist <= thresh["manhattan"] and
        total_score >= thresh["total_score"]
    )

    details = {
        "余弦相似度": cosine_sim,
        "欧氏距离": euclidean_dist,
        "曼哈顿距离": manhattan_dist,
        "总分": total_score,
        "使用的阈值": thresh
    }

    return bool(is_match), float(total_score), details


def get_confidence_level(score):
    if score >= 85:
        return "极高"
    elif score >= 75:
        return "很高"
    elif score >= 65:
        return "中等"
    elif score >= 55:
        return "较低"
    else:
        return "很低"


# ======================
# API 接口
# ======================

@app.route('/api/face/extract', methods=['POST'])
def extract_face_encoding():
    try:
        data = request.get_json()
        if not data or 'image' not in data:
            return jsonify({
                "success": False,
                "error": "请求体缺失或缺少 'image' 字段"
            }), 400

        image_b64 = data['image']
        image_np = decode_base64_image(image_b64)

        # 使用HOG检测器，检测不到则使用CNN重试
        face_locations = face_recognition.face_locations(image_np)
        if len(face_locations) == 0:
            # HOG检测不到人脸，尝试CNN模型（更慢但更准确）
            logger.info("HOG未检测到人脸，尝试CNN模型...")
            face_locations = face_recognition.face_locations(image_np, model="cnn")
        if len(face_locations) == 0:
            return jsonify({
                "success": False,
                "error": "图像中未检测到人脸，请确保脸部正对镜头，光线充足"
            }), 400
        if len(face_locations) > 1:
            return jsonify({
                "success": False,
                "error": "图像中检测到多张人脸，请提供仅含一张人脸的图像"
            }), 400

        # 增强异常捕获：防止 dlib 内部崩溃
        try:
            encodings = face_recognition.face_encodings(image_np, face_locations, num_jitters=1, model="small")
            if not encodings:
                raise ValueError("无法生成有效人脸特征")
            encoding = encodings[0]
        except Exception as e:
            logger.error(f"dlib 特征提取失败: {str(e)}")
            return jsonify({
                "success": False,
                "error": "人脸特征提取失败，请提供清晰、正脸、光照良好的图像"
            }), 500

        logger.info(f"人脸特征提取成功，维度: {len(encoding)}")
        return jsonify({
            "success": True,
            "face_encoding": encoding.tolist(),
            "encoding_length": len(encoding),
            "confidence_level": get_confidence_level(100)
        })

    except ValueError as ve:
        logger.error(f"输入错误: {ve}")
        return jsonify({"success": False, "error": str(ve)}), 400
    except Exception as e:
        logger.error(f"服务器内部错误: {e}")
        return jsonify({"success": False, "error": "服务器内部错误"}), 500


@app.route('/api/face/compare', methods=['POST'])
def compare_faces():
    try:
        data = request.get_json()
        if not data:
            return jsonify({"success": False, "error": "请求体为空"}), 400

        enc1 = None
        encoding1 = data.get('encoding1')
        if encoding1 is not None:
            if not isinstance(encoding1, list) or len(encoding1) != 128:
                return jsonify({"success": False, "error": "'encoding1' 必须是长度为 128 的浮点数列表"}), 400
            enc1 = np.array(encoding1, dtype=np.float64)
        else:
            image1_b64 = data.get('image1')
            if not image1_b64:
                return jsonify({"success": False, "error": "缺少 'image1' 或 'encoding1' 字段"}), 400
            img1_np = decode_base64_image(image1_b64)
            # 使用HOG检测器，检测不到则使用CNN重试
            enc1_list = face_recognition.face_encodings(img1_np)
            if not enc1_list:
                # HOG检测不到人脸，尝试CNN模型
                logger.info("image1 HOG未检测到人脸，尝试CNN模型...")
                enc1_list = face_recognition.face_encodings(img1_np, model="cnn")
            if not enc1_list:
                return jsonify({"success": False, "error": "当前图像中未检测到人脸，请确保脸部正对镜头，光线充足"}), 400
            enc1 = enc1_list[0]

        encoding2 = data.get('encoding2')
        image2_b64 = data.get('image2')

        if encoding2 is not None:
            if not isinstance(encoding2, list) or len(encoding2) != 128:
                return jsonify({
                    "success": False,
                    "error": "'encoding2' 必须是长度为 128 的浮点数列表"
                }), 400
            enc2 = np.array(encoding2, dtype=np.float64)
        elif image2_b64 is not None:
            img2_np = decode_base64_image(image2_b64)
            # 使用HOG检测器，检测不到则使用CNN重试
            enc2_list = face_recognition.face_encodings(img2_np)
            if not enc2_list:
                # HOG检测不到人脸，尝试CNN模型
                logger.info("image2 HOG未检测到人脸，尝试CNN模型...")
                enc2_list = face_recognition.face_encodings(img2_np, model="cnn")
            if not enc2_list:
                return jsonify({"success": False, "error": "参考图像中未检测到人脸，请确保脸部正对镜头，光线充足"}), 400
            enc2 = enc2_list[0]
        else:
            return jsonify({
                "success": False,
                "error": "必须提供 'encoding2' 或 'image2' 之一"
            }), 400

        mode = data.get('mode', 'secure')
        if mode not in ['basic', 'secure']:
            mode = 'secure'

        is_match, total_score, details = comprehensive_similarity(enc1, enc2, mode=mode)
        confidence_level = get_confidence_level(total_score)

        logger.info(f"人脸比对完成 | 模式: {mode} | 匹配: {is_match} | 得分: {total_score:.2f}")

        return jsonify({
            "success": True,
            "result": {
                "is_match": is_match,
                "score": total_score,
                "confidence_level": confidence_level,
                "mode": mode,
                "details": details
            }
        })

    except ValueError as ve:
        logger.error(f"输入错误: {ve}")
        return jsonify({"success": False, "error": str(ve)}), 400
    except Exception as e:
        logger.error(f"服务器内部错误: {e}")
        return jsonify({"success": False, "error": "服务器内部错误"}), 500


@app.route('/api/face/compare_batch', methods=['POST'])
def compare_faces_batch():
    """
    批量比对：一次性比对 encoding1 与 encodings2 列表，返回最佳匹配结果
    请求体：
      {
        "encoding1": [128 floats],
        "encodings2": [[128 floats], [128 floats], ...],
        "mode": "secure" | "basic"
      }
    """
    try:
        data = request.get_json()
        if not data:
            return jsonify({"success": False, "error": "请求体为空"}), 400

        encoding1 = data.get('encoding1')
        encodings2 = data.get('encodings2')
        mode = data.get('mode', 'secure')
        if mode not in ['basic', 'secure']:
            mode = 'secure'

        if not isinstance(encoding1, list) or len(encoding1) != 128:
            return jsonify({"success": False, "error": "'encoding1' 必须是长度为 128 的浮点数列表"}), 400
        if not isinstance(encodings2, list) or len(encodings2) == 0:
            return jsonify({"success": False, "error": "'encodings2' 必须是包含至少一个特征向量的列表"}), 400

        enc1 = np.array(encoding1, dtype=np.float64)
        best_index = -1
        best_score = -1.0
        best_match = False
        scores = []
        matches = []

        for idx, enc in enumerate(encodings2):
            if not isinstance(enc, list) or len(enc) != 128:
                scores.append(None)
                matches.append(False)
                continue
            enc2 = np.array(enc, dtype=np.float64)
            is_match, total_score, _ = comprehensive_similarity(enc1, enc2, mode=mode)
            scores.append(float(total_score))
            matches.append(bool(is_match))
            if is_match and total_score > best_score:
                best_score = float(total_score)
                best_index = idx
                best_match = True

        confidence_level = get_confidence_level(best_score if best_score >= 0 else 0.0)
        logger.info(f"批量人脸比对完成 | 模式: {mode} | 最佳索引: {best_index} | 匹配: {best_match} | 得分: {best_score:.2f}")

        return jsonify({
            "success": True,
            "result": {
                "best_index": best_index,
                "is_match": best_match,
                "best_score": best_score,
                "confidence_level": confidence_level,
                "mode": mode,
                "scores": scores,
                "matches": matches
            }
        })
    except ValueError as ve:
        logger.error(f"输入错误: {ve}")
        return jsonify({"success": False, "error": str(ve)}), 400
    except Exception as e:
        logger.error(f"服务器内部错误: {e}")
        return jsonify({"success": False, "error": "服务器内部错误"}), 500


@app.route('/health', methods=['GET'])
def health_check():
    """标准健康检查接口（K8s 友好）"""
    return jsonify({"status": "ok"}), 200


@app.route('/info', methods=['GET'])
def service_info():
    """服务信息接口（含版本）"""
    return jsonify({
        "service": "face-comparison-api",
        "version": "1.0",
        "face_recognition_version": face_recognition.__version__,
        "numpy_version": np.__version__
    })


# ======================
# 启动入口
# ======================

if __name__ == '__main__':
    print("🚀 正在启动人脸比对服务（最终生产优化版）...")
    print(f"   - face_recognition 版本: {face_recognition.__version__}")
    print(f"   - NumPy 版本: {np.__version__}")
    print("   - 特征提取: POST /api/face/extract")
    print("   - 人脸比对: POST /api/face/compare")
    print("   - 健康检查: GET /health")
    print("   - 服务信息: GET /info")
    print("   - 监听地址: http://0.0.0.0:5000")
    # 使用gunicorn作为生产WSGI服务器，增加超时时间
    import os
    os.system("gunicorn -w 1 -b 0.0.0.0:5000 --timeout 120 face_api:app")
