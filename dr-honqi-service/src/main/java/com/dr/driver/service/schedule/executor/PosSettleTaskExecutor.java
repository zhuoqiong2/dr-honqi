package com.dr.driver.service.schedule.executor;

import com.dr.driver.common.clients.dragonrisehk.model.request.AppPosMeterRequest;
import com.dr.driver.common.clients.dragonrisehk.model.request.AppVidTxnRequest;
import com.dr.driver.common.clients.dragonrisehk.model.response.AppPosMeterResponse;
import com.dr.driver.common.clients.dragonrisehk.model.response.AppVidTxnResponse;
import com.dr.driver.common.clients.dragonrisehk.strategy.AppPosMeterStrategy;
import com.dr.driver.common.clients.dragonrisehk.strategy.AppVidTxnStrategy;
import com.dr.driver.common.clients.CommonResponse;
import com.dr.driver.service.entity.DriverVehicleOrder;
import com.dr.driver.service.entity.DriverVehicleOrderEventDetail;
import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.schedule.TaskExecutor;
import com.dr.driver.service.schedule.TaskResult;
import com.dr.driver.service.service.DriverVehicleOrderEventDetailService;
import com.dr.driver.service.service.DriverVehicleOrderService;
import com.dr.driver.service.service.VehicleService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * POS结算定时任务执行器
 * 支持手动运行：传入startTime/endTime/driverIds/vids参数
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PosSettleTaskExecutor implements TaskExecutor {

    private final AppVidTxnStrategy appVidTxnStrategy;
    private final AppPosMeterStrategy appPosMeterStrategy;
    private final VehicleService vehicleService;
    private final DriverVehicleOrderEventDetailService driverVehicleOrderEventDetailService;
    private final DriverVehicleOrderService driverVehicleOrderService;

    private final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public TaskResult execute(SysScheduleTask task) {
        long startTime = System.currentTimeMillis();

        // 解析taskParams参数
        String taskParams = task.getTaskParams();
        List<Long> driverIds = null;
        List<Long> vids = null;
        String startTimeParam = null;
        String endTimeParam = null;

        if (taskParams != null && !taskParams.isEmpty()) {
            try {
                ObjectMapper mapper = new ObjectMapper();
                JsonNode node = mapper.readTree(taskParams);
                driverIds = parseIds(node.get("driverIds"));
                vids = parseIds(node.get("vids"));
                startTimeParam = getTextValue(node, "startTime");
                endTimeParam = getTextValue(node, "endTime");
            } catch (Exception e) {
                log.warn("解析taskParams失败: {}", e.getMessage());
            }
        }

        log.info("POS结算参数: driverIds={}, vids={}, startTime={}, endTime={}",
                driverIds, vids, startTimeParam, endTimeParam);

        try {
            // 获取昨天和今天的日期
            LocalDate yesterday = LocalDate.now().minusDays(1);
            LocalDate today = LocalDate.now();

            // 查询所有需要结算的事件明细（pos_settle_status=0，且不是今天的）
            List<DriverVehicleOrderEventDetail> allPendingDetails = driverVehicleOrderEventDetailService.lambdaQuery()
                    .eq(DriverVehicleOrderEventDetail::getPosSettleStatus, 0)
                    .ne(DriverVehicleOrderEventDetail::getSplitDate, today)
                    .list();

            if (allPendingDetails == null || allPendingDetails.isEmpty()) {
                return TaskResult.success("没有需要结算的事件明细", null, null, System.currentTimeMillis() - startTime);
            }
            log.info("待结算事件明细数量: {}", allPendingDetails.size());

            int successCount = 0;
            int failCount = 0;

            // 按订单ID分组
            Map<Long, List<DriverVehicleOrderEventDetail>> detailsByOrderId = allPendingDetails.stream()
                    .collect(Collectors.groupingBy(DriverVehicleOrderEventDetail::getOriginalOrderId));

            for (Map.Entry<Long, List<DriverVehicleOrderEventDetail>> entry : detailsByOrderId.entrySet()) {
                try {
                    Long orderId = entry.getKey();
                    List<DriverVehicleOrderEventDetail> orderDetails = entry.getValue();
                    if (orderDetails == null || orderDetails.isEmpty()) {
                        continue;
                    }

                    // 获取车牌号
                    Long vehicleId = orderDetails.get(0).getVehicleId();
                    if (vehicleId == null) {
                        log.warn("订单 {} 没有vehicleId，跳过", orderId);
                        continue;
                    }
                    String licensePlate = vehicleService.getById(vehicleId).getLicensePlate();

                    // 处理该订单的所有待结算明细
                    for (DriverVehicleOrderEventDetail detail : orderDetails) {
                        LocalDate splitDate = detail.getSplitDate();
                        String startTimeStr = detail.getStartTime() != null ? detail.getStartTime().format(FORMATTER) : null;
                        String endTimeStr = detail.getEndTime() != null ? detail.getEndTime().format(FORMATTER) : null;

                        if (startTimeStr == null || endTimeStr == null) {
                            continue;
                        }

                        // 调用pos-meter接口获取总金额和总次数
                        BigDecimal totalAmount = BigDecimal.ZERO;
                        int totalCount = 0;
                        boolean posMeterHasData = false;

                        AppPosMeterRequest posMeterRequest = new AppPosMeterRequest();
                        posMeterRequest.setVid(licensePlate);
                        posMeterRequest.setSt_t(startTimeStr);
                        posMeterRequest.setEnd_t(endTimeStr);

                        try {
                            CommonResponse<AppPosMeterResponse> posMeterResponse = appPosMeterStrategy.invoke(posMeterRequest);
                            if (posMeterResponse != null && posMeterResponse.getData() != null
                                    && posMeterResponse.getData().getItems() != null
                                    && !posMeterResponse.getData().getItems().isEmpty()) {
                                posMeterHasData = true;
                                List<AppPosMeterResponse.PosMeterItem> meterItems = posMeterResponse.getData().getItems();
                                for (AppPosMeterResponse.PosMeterItem meterItem : meterItems) {
                                    if (meterItem.getTotal() != null) {
                                        totalAmount = totalAmount.add(new BigDecimal(meterItem.getTotal()));
                                        totalCount++;
                                    }
                                }
                            }
                        } catch (Exception e) {
                            log.warn("明细 {} 调用pos-meter失败: {}", detail.getId(), e.getMessage());
                        }

                        // 调用外部API获取POS数据
                        BigDecimal posAmount = BigDecimal.ZERO;
                        int posCount = 0;
                        boolean vidTxnHasData = false;

                        AppVidTxnRequest vidTxnRequest = new AppVidTxnRequest();
                        vidTxnRequest.setVid(licensePlate);
                        vidTxnRequest.setSt_t(startTimeStr);
                        vidTxnRequest.setEnd_t(endTimeStr);

                        try {
                            CommonResponse<AppVidTxnResponse> vidTxnResponse = appVidTxnStrategy.invoke(vidTxnRequest);
                            if (vidTxnResponse != null && vidTxnResponse.getData() != null
                                    && vidTxnResponse.getData().getItems() != null
                                    && !vidTxnResponse.getData().getItems().isEmpty()) {
                                vidTxnHasData = true;
                                List<AppVidTxnResponse.VidTxnItem> txnItems = vidTxnResponse.getData().getItems();
                                for (AppVidTxnResponse.VidTxnItem txnItem : txnItems) {
                                    if (txnItem.getPay_amount() != null) {
                                        posAmount = posAmount.add(new BigDecimal(txnItem.getPay_amount()));
                                        posCount++;
                                    }
                                }
                            }
                        } catch (Exception e) {
                            log.warn("明细 {} 调用vid-txn失败: {}", detail.getId(), e.getMessage());
                        }

                        // 计算现金金额和现金次数
                        // 现金 = pos-meter(总) - vid-txn(POS)
                        BigDecimal cashAmount = BigDecimal.ZERO;
                        int cashCount = 0;
                        if (posMeterHasData) {
                            cashAmount = totalAmount.subtract(posAmount);
                            cashCount = totalCount - posCount;
                            if (cashAmount.compareTo(BigDecimal.ZERO) < 0) {
                                cashAmount = BigDecimal.ZERO;
                                cashCount = 0;
                            }
                        }

                        // 判断该明细的pos_settle_status
                        int detailPosSettleStatus;
                        if (splitDate.equals(yesterday)) {
                            // 昨天：API返回有数据则设置为1，否则保持0
                            detailPosSettleStatus = (posMeterHasData || vidTxnHasData) ? 1 : 0;
                        } else {
                            // 前天及更早：无论API返回什么都要设置为1
                            detailPosSettleStatus = 1;
                        }

                        // 更新事件明细
                        DriverVehicleOrderEventDetail updateDetail = new DriverVehicleOrderEventDetail();
                        updateDetail.setId(detail.getId());
                        updateDetail.setPosAmount(posAmount);
                        updateDetail.setPosCount(posCount);
                        updateDetail.setCashAmount(cashAmount);
                        updateDetail.setCashCount(cashCount);
                        updateDetail.setPosSettleStatus(detailPosSettleStatus);
                        updateDetail.setUpdateTime(LocalDateTime.now());
                        driverVehicleOrderEventDetailService.updateById(updateDetail);

                        // 累加POS和现金数据到driver_vehicle_order表
                        DriverVehicleOrder order = driverVehicleOrderService.getById(orderId);
                        if (order != null) {
                            DriverVehicleOrder updateOrder = new DriverVehicleOrder();
                            updateOrder.setId(orderId);
                            // 累加POS金额
                            BigDecimal existingPosMoney = order.getPosMoneyTotal() != null ? order.getPosMoneyTotal() : BigDecimal.ZERO;
                            updateOrder.setPosMoneyTotal(existingPosMoney.add(posAmount));
                            // 累加POS笔数
                            Integer existingPosCount = order.getPosCount() != null ? order.getPosCount() : 0;
                            updateOrder.setPosCount(existingPosCount + posCount);
                            // 累加现金金额
                            BigDecimal existingCashAmount = order.getPosCashAmount() != null ? order.getPosCashAmount() : BigDecimal.ZERO;
                            updateOrder.setPosCashAmount(existingCashAmount.add(cashAmount));
                            // 累加现金笔数
                            Integer existingCashCount = order.getPosCashCount() != null ? order.getPosCashCount() : 0;
                            updateOrder.setPosCashCount(existingCashCount + cashCount);
                            driverVehicleOrderService.updateById(updateOrder);
                            log.info("订单 {} 累加数据: posMoneyTotal={}, posCount={}, cashAmount={}, cashCount={}",
                                    orderId, existingPosMoney.add(posAmount), existingPosCount + posCount,
                                    existingCashAmount.add(cashAmount), existingCashCount + cashCount);
                        }

                        successCount++;
                    }

                    log.info("订单 {} 结算完成，处理{}条明细", orderId, orderDetails.size());

                } catch (Exception e) {
                    failCount++;
                    log.error("订单 {} POS结算失败: {}", entry.getKey(), e.getMessage(), e);
                }
            }

            return TaskResult.success("结算完成，成功: " + successCount + " 条，失败: " + failCount + " 条",
                    null, null, System.currentTimeMillis() - startTime);

        } catch (Exception e) {
            log.error("POS结算任务失败: {}", e.getMessage(), e);
            return TaskResult.failure("任务执行失败: " + e.getMessage(),
                    null, null, System.currentTimeMillis() - startTime, e);
        }
    }

    /**
     * 解析ID列表
     */
    private List<Long> parseIds(JsonNode node) {
        if (node == null) {
            return null;
        }
        List<Long> ids = new ArrayList<>();
        if (node.isArray()) {
            for (JsonNode idNode : node) {
                ids.add(idNode.asLong());
            }
        } else if (node.isTextual()) {
            String text = node.asText();
            if (text != null && !text.isEmpty()) {
                for (String s : text.split(",")) {
                    try {
                        ids.add(Long.parseLong(s.trim()));
                    } catch (NumberFormatException ignored) {}
                }
            }
        }
        return ids.isEmpty() ? null : ids;
    }

    /**
     * 获取文本值
     */
    private String getTextValue(JsonNode node, String fieldName) {
        if (node == null || node.get(fieldName) == null) {
            return null;
        }
        String value = node.get(fieldName).asText();
        return value != null && !value.isEmpty() ? value : null;
    }

    @Override
    public String getTaskType() {
        return "POS_SETTLE";
    }
}