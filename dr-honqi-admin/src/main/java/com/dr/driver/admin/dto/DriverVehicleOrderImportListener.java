package com.dr.driver.admin.dto;

import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.read.listener.ReadListener;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.entity.DriverVehicleOrder;
import com.dr.driver.service.mapper.DriverVehicleOrderMapper;
import com.dr.driver.service.service.DriverUserService;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 司机租车订单导入监听器
 */
@Slf4j
public class DriverVehicleOrderImportListener implements ReadListener<DriverVehicleOrderTemplate> {

    private final DriverUserService driverUserService;
    private final DriverVehicleOrderMapper driverVehicleOrderMapper;
    private int successCount = 0;
    private int failCount = 0;
    private List<String> failedUsernames = new ArrayList<>();

    public DriverVehicleOrderImportListener(DriverUserService driverUserService, DriverVehicleOrderMapper driverVehicleOrderMapper) {
        this.driverUserService = driverUserService;
        this.driverVehicleOrderMapper = driverVehicleOrderMapper;
    }

    @Override
    public void invoke(DriverVehicleOrderTemplate template, AnalysisContext context) {
        try {
            // 校验用户名不能为空
            if (template.getUsername() == null || template.getUsername().trim().isEmpty()) {
                log.warn("用户名不能为空");
                failedUsernames.add("[空用户名]");
                failCount++;
                return;
            }

            DriverUser driverUser = driverUserService.getByUsername(template.getUsername());
            if (driverUser == null) {
                log.warn("司机不存在: {}", template.getUsername());
                failedUsernames.add(template.getUsername());
                failCount++;
                return;
            }

            // 校验取车时间不能为空
            if (template.getActualPickupTime() == null || template.getActualPickupTime().trim().isEmpty()) {
                log.warn("实际取车时间不能为空，用户名: {}", template.getUsername());
                failedUsernames.add(template.getUsername() + "[取车时间为空]");
                failCount++;
                return;
            }

            // 校验还车时间不能为空
            if (template.getActualReturnTime() == null || template.getActualReturnTime().trim().isEmpty()) {
                log.warn("实际还车时间不能为空，用户名: {}", template.getUsername());
                failedUsernames.add(template.getUsername() + "[还车时间为空]");
                failCount++;
                return;
            }

            // 校验行驶里程不能为空
            if (template.getDrivingMileage() == null) {
                log.warn("行驶里程不能为空，用户名: {}", template.getUsername());
                failedUsernames.add(template.getUsername() + "[里程为空]");
                failCount++;
                return;
            }

            // 校验POS次数不能为空
            if (template.getPosCount() == null) {
                log.warn("POS次数不能为空，用户名: {}", template.getUsername());
                failedUsernames.add(template.getUsername() + "[POS次数为空]");
                failCount++;
                return;
            }

            String orderNo = "ORD" + System.currentTimeMillis() + (int)(Math.random() * 1000);

            DriverVehicleOrder order = new DriverVehicleOrder();
            order.setDriverId(driverUser.getId());
            order.setVehicleId(1L);
            order.setOrderNo(orderNo);
            if (template.getActualPickupTime() != null) {
                order.setActualPickupTime(LocalDateTime.parse(template.getActualPickupTime()));
            }
            if (template.getActualReturnTime() != null) {
                order.setActualReturnTime(LocalDateTime.parse(template.getActualReturnTime()));
            }
            order.setDrivingMileage(template.getDrivingMileage());
            order.setPosMoneyTotal(template.getPosMoneyTotal());
            order.setPosCount(template.getPosCount());
            order.setPosCashAmount(template.getPosCashAmount());
            order.setPosCashCount(template.getPosCashCount());
            order.setOrderStatus(1); // 已结单
            driverVehicleOrderMapper.insert(order);
            successCount++;
        } catch (Exception e) {
            log.error("导入司机租车订单失败: {}", e.getMessage());
            failedUsernames.add(template.getUsername() + "[数据错误]");
            failCount++;
        }
    }

    @Override
    public void doAfterAllAnalysed(AnalysisContext context) {
        log.info("导入完成，成功 {} 条，失败 {} 条", successCount, failCount);
    }

    public int getSuccessCount() {
        return successCount;
    }

    public int getFailCount() {
        return failCount;
    }

    public List<String> getFailedUsernames() {
        return failedUsernames;
    }
}