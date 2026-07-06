package com.dr.driver.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 车辆充电/换电列表返回DTO
 */
@Data
@Schema(description = "车辆充电/换电列表返回DTO")
public class VehicleChargeListDTO {

    @Schema(description = "ID")
    private Long id;

    @Schema(description = "司机ID")
    private Long driverId;

    @Schema(description = "类型（1=充电 2=换电）")
    private Integer type;

    @Schema(description = "手机号")
    private String phone;

    @Schema(description = "车牌号")
    private String plateNumber;

    @Schema(description = "充电日期")
    private String chargeDate;

    @Schema(description = "RWB结算状态（0=待结算 1=已结算 2=未匹配到司机）")
    private Integer rwbSettleStatus;

    @Schema(description = "充电时间")
    private String chargeStartTime;

    @Schema(description = "充电电量")
    private BigDecimal chargeAmount;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "订单号")
    private String orderId;

    public static VehicleChargeListDTO fromMap(Map<String, Object> map) {
        VehicleChargeListDTO dto = new VehicleChargeListDTO();
        dto.setId(getLong(map, "id"));
        dto.setDriverId(getLong(map, "driverId"));
        dto.setType(getInteger(map, "type"));
        dto.setPhone(getString(map, "phone"));
        dto.setPlateNumber(getString(map, "plateNumber"));
        dto.setChargeDate(getString(map, "chargeDate"));
        dto.setRwbSettleStatus(getInteger(map, "rwbSettleStatus"));
        dto.setChargeStartTime(getString(map, "chargeStartTime"));
        dto.setChargeAmount(getBigDecimal(map, "chargeAmount"));
        dto.setCreateTime(getLocalDateTime(map, "createTime"));
        dto.setOrderId(getString(map, "orderId"));
        return dto;
    }

    private static Long getLong(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) return null;
        if (value instanceof Long) return (Long) value;
        if (value instanceof Number) return ((Number) value).longValue();
        return Long.parseLong(value.toString());
    }

    private static Integer getInteger(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) return null;
        if (value instanceof Integer) return (Integer) value;
        if (value instanceof Number) return ((Number) value).intValue();
        return Integer.parseInt(value.toString());
    }

    private static String getString(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value == null ? null : value.toString();
    }

    private static BigDecimal getBigDecimal(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) return null;
        if (value instanceof BigDecimal) return (BigDecimal) value;
        return new BigDecimal(value.toString());
    }

    private static LocalDateTime getLocalDateTime(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) return null;
        if (value instanceof LocalDateTime) return (LocalDateTime) value;
        return LocalDateTime.parse(value.toString());
    }
}