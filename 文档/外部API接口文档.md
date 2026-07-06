# 外部API接口文档

## 基础信息
- 基础路径: `/driver`
- 认证: login接口无需token，其他接口需要token

---

## 1. 登录接口

### 请求
```
POST /driver/login
Content-Type: application/json
```

### 请求参数
| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| username | string | 是 | 用户名 |
| password | string | 是 | 密码 |

### 响应示例
```json
{
  "code": 200,
  "msg": "操作成功",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9..."
  }
}
```

### 错误码
| code | 说明 |
|------|------|
| 401 | 用户名不存在/密码错误/账号已被禁用 |

---

## 2. 订单查询接口

### 请求
```
POST /driver/orderList
Authorization: Bearer <token>
Content-Type: application/json
```

### 请求参数
| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| startTime | string | 是 | 开始日期 (YYYY-MM-DD) |
| endTime | string | 是 | 结束日期 (YYYY-MM-DD) |
| vid | string | 是 | 车牌号 |

### 响应示例
```json
{
  "code": 200,
  "msg": "操作成功",
  "data": [
    {
      "phone": "13800138000",
      "vnm": "粤B12345",
      "startTime": "2026-06-01 08:30:00",
      "endTime": "2026-06-01 18:20:00"
    }
  ]
}
```

### 返回字段说明
| 字段 | 说明 |
|------|------|
| phone | 司机手机号 |
| vnm | 车牌号 |
| startTime | 实际取车时间 |
| endTime | 实际还车时间 |

### 错误码
| code | 说明 |
|------|------|
| 400 | 车牌号不存在 |
| 500 | 查询失败 |