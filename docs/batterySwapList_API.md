# 查询换电数据

POST /driver/batterySwapList

## 描述
根据日期范围查询换电数据，返回指定时间段内的所有换电记录。

## 请求参数

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| startTime | String | 是 | 开始日期，格式：YYYY-MM-DD |
| endTime | String | 是 | 结束日期，格式：YYYY-MM-DD |

## 返回字段

| 字段名 | 类型 | 说明 |
|--------|------|------|
| orderId | String | 订单ID |
| userId | Long | 用户ID |
| chargeAmount | BigDecimal | 换电电量（度） |
| plateNumber | String | 车牌号 |
| stationName | String | 充电站名称 |
| stationId | Long | 充电站ID |
| orderTime | String | 订单时间 |
| opCompanyName | String | 运营公司名称 |

## 请求示例

```json
{
  "startTime": "2026-06-01",
  "endTime": "2026-06-30"
}
```

## 返回示例

```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "orderId": "3937123908989275931",
      "userId": 400388086967756571,
      "chargeAmount": 38.8202,
      "plateNumber": "VG9631",
      "stationName": "葵青青衣站",
      "stationId": 1001254,
      "orderTime": "2026/6/21 15:40",
      "opCompanyName": "寳興車行有限公司"
    }
  ]
}
```