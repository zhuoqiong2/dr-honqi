package com.dr.driver.admin.dto;

import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.read.listener.ReadListener;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.entity.VehicleCharge;
import com.dr.driver.service.mapper.VehicleChargeMapper;
import com.dr.driver.service.service.DriverUserService;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 车辆充电记录导入监听器
 */
@Slf4j
public class VehicleChargeImportListener implements ReadListener<VehicleChargeTemplate> {

    private final DriverUserService driverUserService;
    private final VehicleChargeMapper vehicleChargeMapper;
    private final Integer importType;  // 1-充电，2-换电
    @Getter
    private int successCount = 0;
    @Getter
    private int failCount = 0;
    @Getter
    private final List<String> failedUsernames = new ArrayList<>();

    public VehicleChargeImportListener(DriverUserService driverUserService, VehicleChargeMapper vehicleChargeMapper, Integer importType) {
        this.driverUserService = driverUserService;
        this.vehicleChargeMapper = vehicleChargeMapper;
        this.importType = importType;
    }

    @Override
    public void invoke(VehicleChargeTemplate template, AnalysisContext context) {
        try {
            // 判断orderId是否已存在
            String orderId = template.getOrderId();
            if (orderId != null && !orderId.isEmpty()) {
                int existCount = vehicleChargeMapper.countByOrderId(orderId);
                if (existCount > 0) {
                    // 已存在，跳过
                    log.info("orderId={} 已存在，跳过", orderId);
                    return;
                }
            }

            // 不匹配用户，直接设置rwbSettleStatus=0
            String phone = template.getPhone();
            Long driverId = null;
            Long userId = template.getUserId();  // 从Excel读取userId
            int rwbSettleStatus = 0;  // 固定为0

            // 直接使用orderTime
            String orderTime = template.getOrderTime();
            log.info("导入数据: userId={}, phone={}, orderId={}, orderTime='{}', chargeAmount={}, chargeFee={}, dt='{}'",
                    template.getUserId(), phone, orderId, orderTime,
                    template.getChargeAmount(), template.getChargeFee(), template.getDt());

            // 充电电量和费用默认为10
            BigDecimal chargeAmount = template.getChargeAmount() != null ? template.getChargeAmount() : new BigDecimal("10");
            BigDecimal chargeFee = template.getChargeFee() != null ? template.getChargeFee() : new BigDecimal("10");

            VehicleCharge vc = new VehicleCharge();
            vc.setDriverId(driverId);
            vc.setUserId(userId);
            vc.setPhone(phone);
            vc.setPlateNumber(template.getPlateNumber());
            vc.setType(importType);  // 使用导入时传入的类型
            vc.setOrderId(orderId);
            vc.setCityName(template.getCityName());
            vc.setStationId(template.getStationId());
            vc.setStationName(template.getStationName());
            vc.setOpCompanyName(template.getOpCompanyName());
            // 设置订单时间
            if (orderTime != null && !orderTime.trim().isEmpty()) {
                vc.setOrderTime(orderTime);
            }

            // 设置换电日期（用dt）
            String dt = template.getDt();
            if (dt != null && dt.length() == 8) {
                vc.setChargeDate(dt.substring(0, 4) + "-" + dt.substring(4, 6) + "-" + dt.substring(6, 8));
            }

            vc.setChargeAmount(chargeAmount);
            vc.setChargeFee(chargeFee);
            vc.setRwbSettleStatus(rwbSettleStatus);  // 0-已匹配，2-未匹配
            vehicleChargeMapper.insert(vc);
            successCount++;
        } catch (Exception e) {
            log.error("导入车辆充电记录失败: {}", e.getMessage());
//            failedUsernames.add(phone + "[数据错误]");
            failCount++;
        }
    }

    private String getString(String orderTime) {
        String orderTimeStr = orderTime.trim();
        // 替换 / 为 -
        orderTimeStr = orderTimeStr.replace("/", "-");
        // 处理纯日期格式如 20260621
        if (!orderTimeStr.contains("-") && orderTimeStr.length() == 8) {
            orderTimeStr = orderTimeStr.substring(0, 4) + "-" + orderTimeStr.substring(4, 6) + "-" + orderTimeStr.substring(6, 8) + " 00:00:00";
        } else {
            // 处理带日期时间格式
            String[] parts = orderTimeStr.split(" ");
            if (parts.length >= 1) {
                String[] dateParts = parts[0].split("-");
                if (dateParts.length == 3) {
                    String month = dateParts[1].length() == 1 ? "0" + dateParts[1] : dateParts[1];
                    String day = dateParts[2].length() == 1 ? "0" + dateParts[2] : dateParts[2];
                    String time = parts.length > 1 ? parts[1] : "00:00:00";
                    orderTimeStr = dateParts[0] + "-" + month + "-" + day + " " + time;
                    // 确保时间有秒（如果只有时:分则加秒）
                    String[] timeParts = time.split(":");
                    if (timeParts.length == 2) {
                        orderTimeStr = dateParts[0] + "-" + month + "-" + day + " " + time + ":00";
                    }
                }
            }
        }
        return orderTimeStr;
    }

    @Override
    public void doAfterAllAnalysed(AnalysisContext context) {
        log.info("导入完成，成功 {} 条，失败 {} 条", successCount, failCount);
    }

}