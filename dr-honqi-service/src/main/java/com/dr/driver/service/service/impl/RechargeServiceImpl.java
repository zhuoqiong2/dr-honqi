package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dr.driver.common.common.context.AppUserContext;
import com.dr.driver.common.common.util.RedissonLuaDistributedLockUtil;
import com.dr.driver.service.dto.PaymentRequestDTO;
import com.dr.driver.service.dto.PaymentResponseDTO;
import com.dr.driver.service.dto.RechargeRequestDTO;
import com.dr.driver.service.dto.RechargeResponseDTO;
import com.dr.driver.service.entity.DriverRechargeRecord;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.entity.DriverWalletTransactionLog;
import com.dr.driver.service.mapper.DriverRechargeRecordMapper;
import com.dr.driver.service.mapper.DriverUserMapper;
import com.dr.driver.common.common.constant.RedissonDistributedConstant;
import com.dr.driver.service.service.RechargeService;
import com.dr.driver.service.service.WalletService;
import com.dr.driver.service.service.WalletTransactionService;
import com.dr.driver.service.payment.PaymentStrategyFactory;
import com.dr.driver.common.common.enums.TradeStatusEnum;
import com.dr.driver.common.common.enums.TradeTypeEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 充值服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RechargeServiceImpl implements RechargeService {

    private final DriverRechargeRecordMapper driverRechargeRecordMapper;
    private final DriverUserMapper driverUserMapper;
    private final WalletService walletService;
    private final WalletTransactionService walletTransactionService;
    private final PaymentStrategyFactory paymentStrategyFactory;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RechargeResponseDTO recharge(RechargeRequestDTO requestDTO) {
        long startTime = System.currentTimeMillis();
        log.info("开始处理充值请求: {}", requestDTO);

        try {
            // 1. 从token中获取司机ID和操作人信息
            Long driverId = AppUserContext.getCurrentUserId();
            String operator = AppUserContext.getCurrentUsername();
            
            if (driverId == null) {
                log.warn("充值请求失败: 未获取到用户信息");
                return buildErrorResponse("401", "未获取到用户信息，请重新登录");
            }

            // 2. 验证司机是否存在
            DriverUser driverUser = driverUserMapper.selectById(driverId);
            if (driverUser == null) {
                log.warn("充值请求失败: 司机不存在，driverId={}", driverId);
                return buildErrorResponse("404", "司机不存在");
            }

            // 3. 验证充值金额
            if (requestDTO.getRechargeAmount() == null || requestDTO.getRechargeAmount().compareTo(BigDecimal.ZERO) <= 0) {
                log.warn("充值请求失败: 充值金额无效，amount={}", requestDTO.getRechargeAmount());
                return buildErrorResponse("400", "充值金额无效");
            }

            // 验证金额精度（最多两位小数）
            if (requestDTO.getRechargeAmount().scale() > 2) {
                log.warn("充值请求失败: 充值金额精度不正确，amount={}", requestDTO.getRechargeAmount());
                return buildErrorResponse("400", "充值金额精度不正确，最多支持两位小数");
            }

            // 4. 验证支付渠道
            if (requestDTO.getChannelCode() == null || requestDTO.getChannelCode().isEmpty()) {
                log.warn("充值请求失败: 支付渠道为空");
                return buildErrorResponse("400", "支付渠道不能为空");
            }

            // 验证支付渠道合法性
            if (!isValidChannel(requestDTO.getChannelCode())) {
                log.warn("充值请求失败: 不支持的支付渠道，channelCode={}", requestDTO.getChannelCode());
                return buildErrorResponse("400", "不支持的支付渠道");
            }

            // 5. 生成充值单号
            String rechargeNo = "RC" + System.currentTimeMillis();
            log.info("生成充值单号: {}, driverId={}", rechargeNo, driverId);

            // 6. 创建充值记录
            DriverRechargeRecord rechargeRecord = new DriverRechargeRecord();
            rechargeRecord.setChannelCode(requestDTO.getChannelCode());
            rechargeRecord.setRechargeNo(rechargeNo);
            rechargeRecord.setDriverId(driverId);
            rechargeRecord.setRechargeAmount(requestDTO.getRechargeAmount());
            rechargeRecord.setTradeStatus(TradeStatusEnum.PENDING.getCode()); // 待支付
            rechargeRecord.setOperator(operator);
            rechargeRecord.setCreateTime(LocalDateTime.now());
            rechargeRecord.setUpdateTime(LocalDateTime.now());
            
            int insertResult = driverRechargeRecordMapper.insert(rechargeRecord);
            if (insertResult <= 0) {
                log.error("创建充值记录失败: driverId={}, rechargeNo={}", driverId, rechargeNo);
                return buildErrorResponse("500", "创建充值记录失败");
            }
            log.info("创建充值记录成功: driverId={}, rechargeNo={}", driverId, rechargeNo);

            // 7. 调用支付渠道
            PaymentRequestDTO paymentRequestDTO = new PaymentRequestDTO();
            paymentRequestDTO.setChannelCode(requestDTO.getChannelCode());
            paymentRequestDTO.setOrderNo(rechargeNo);
            paymentRequestDTO.setAmount(requestDTO.getRechargeAmount());
            paymentRequestDTO.setTradeType(0); // 0=充值
            paymentRequestDTO.setDriverId(driverId);
            paymentRequestDTO.setDescription("司机充值");

            log.info("调用支付渠道: channelCode={}, rechargeNo={}, amount={}", 
                    requestDTO.getChannelCode(), rechargeNo, requestDTO.getRechargeAmount());

            PaymentResponseDTO paymentResponseDTO = paymentStrategyFactory
                    .getPaymentStrategy(requestDTO.getChannelCode())
                    .recharge(paymentRequestDTO);

            if (paymentResponseDTO.isSuccess()) {
                // 8. 保持充值记录状态为待支付，等待回调后再更新为成功
                rechargeRecord.setThirdTradeNo(paymentResponseDTO.getThirdTradeNo());
                rechargeRecord.setUpdateTime(LocalDateTime.now());
                
                int updateResult = driverRechargeRecordMapper.updateById(rechargeRecord);
                if (updateResult <= 0) {
                    log.error("更新充值记录状态失败: rechargeNo={}", rechargeNo);
                    // 抛出异常，触发事务回滚
                    throw new RuntimeException("更新充值记录状态失败");
                }

                // 9. 构建响应
                RechargeResponseDTO responseDTO = new RechargeResponseDTO();
                responseDTO.setMessage("支付请求已发起");
                responseDTO.setPayUrl(paymentResponseDTO.getPayUrl()); // 设置支付链接

                long endTime = System.currentTimeMillis();
                log.info("充值请求处理成功，耗时: {}ms, rechargeNo={}, driverId={}, amount={}", 
                        (endTime - startTime), rechargeNo, driverId, requestDTO.getRechargeAmount());
                return responseDTO;
            } else {
                // 支付渠道调用失败，抛出异常触发事务回滚
                long endTime = System.currentTimeMillis();
                log.warn("支付渠道调用失败，耗时: {}ms, rechargeNo={}, code={}, message={}", 
                        (endTime - startTime), rechargeNo, paymentResponseDTO.getCode(), paymentResponseDTO.getMessage());
                
                // 抛出异常，触发事务回滚
                throw new RuntimeException("支付渠道调用失败: " + paymentResponseDTO.getMessage());
            }
        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            log.error("充值处理失败，耗时: {}ms, driverId={}, error={}", 
                    (endTime - startTime), AppUserContext.getCurrentUserId(), e.getMessage(), e);
            
            throw new RuntimeException("充值处理失败: " + e.getMessage(), e);
        }
    }

    /**
     * 构建错误响应
     */
    private RechargeResponseDTO buildErrorResponse(String code, String message) {
        RechargeResponseDTO responseDTO = new RechargeResponseDTO();
        responseDTO.setMessage(message);
        return responseDTO;
    }

    @Override
    public RechargeResponseDTO queryRecharge(String rechargeNo) {
        log.info("查询充值记录: {}", rechargeNo);

        DriverRechargeRecord rechargeRecord = driverRechargeRecordMapper.selectOne(
                new LambdaQueryWrapper<DriverRechargeRecord>()
                        .eq(DriverRechargeRecord::getRechargeNo, rechargeNo)
        );

        if (rechargeRecord == null) {
            RechargeResponseDTO responseDTO = new RechargeResponseDTO();
            responseDTO.setMessage("充值记录不存在");
            return responseDTO;
        }

        RechargeResponseDTO responseDTO = new RechargeResponseDTO();
        responseDTO.setMessage("查询成功");

        return responseDTO;
    }

    @Override
    public List<RechargeResponseDTO> queryRechargeByTimeRange(Long driverId, LocalDateTime startTime, LocalDateTime endTime) {
        log.info("按时间范围查询充值记录: driverId={}, startTime={}, endTime={}", driverId, startTime, endTime);

        // 直接使用LocalDateTime类型进行查询
        List<DriverRechargeRecord> rechargeRecords = driverRechargeRecordMapper.selectList(
                new LambdaQueryWrapper<DriverRechargeRecord>()
                        .eq(DriverRechargeRecord::getDriverId, driverId)
                        .ge(DriverRechargeRecord::getCreateTime, startTime)
                        .le(DriverRechargeRecord::getCreateTime, endTime)
                        .orderByDesc(DriverRechargeRecord::getCreateTime)
        );

        // 转换为响应DTO列表
        return rechargeRecords.stream().map(rechargeRecord -> {
            RechargeResponseDTO responseDTO = new RechargeResponseDTO();
            responseDTO.setMessage("查询成功");
            return responseDTO;
        }).collect(java.util.stream.Collectors.toList());
    }

    @Override
    public List<RechargeResponseDTO> queryRechargeByDriverId(Long driverId) {
        log.info("根据司机ID查询所有充值记录: driverId={}", driverId);

        // 查询指定司机的所有充值记录
        List<DriverRechargeRecord> rechargeRecords = driverRechargeRecordMapper.selectList(
                new LambdaQueryWrapper<DriverRechargeRecord>()
                        .eq(DriverRechargeRecord::getDriverId, driverId)
                        .orderByDesc(DriverRechargeRecord::getCreateTime)
        );

        // 转换为响应DTO列表
        return rechargeRecords.stream().map(rechargeRecord -> {
            RechargeResponseDTO responseDTO = new RechargeResponseDTO();
            responseDTO.setMessage("查询成功");
            return responseDTO;
        }).collect(java.util.stream.Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean handleRechargeCallback(String channelCode, String callbackData) {
        log.info("处理充值回调: channelCode={}, callbackData={}", channelCode, callbackData);

        try {
            // 1. 验证回调参数
            if (channelCode == null || channelCode.isEmpty()) {
                log.error("充值回调处理失败: 支付渠道为空");
                return false;
            }

            if (callbackData == null || callbackData.isEmpty()) {
                log.error("充值回调处理失败: 回调数据为空");
                return false;
            }

            // 2. 解析回调数据
            CallbackInfo callbackInfo = parseCallbackData(channelCode, callbackData);
            if (callbackInfo == null || callbackInfo.getOrderNo() == null) {
                log.error("充值回调处理失败: 解析回调数据失败");
                return false;
            }

            String rechargeNo = callbackInfo.getOrderNo();
            String payStatus = callbackInfo.getStatus();

            log.info("解析回调数据成功: rechargeNo={}, payStatus={}", rechargeNo, payStatus);

            // 3. 查询充值记录
            DriverRechargeRecord rechargeRecord = driverRechargeRecordMapper.selectOne(
                    new LambdaQueryWrapper<DriverRechargeRecord>()
                            .eq(DriverRechargeRecord::getRechargeNo, rechargeNo)
            );

            if (rechargeRecord == null) {
                log.error("充值回调处理失败: 充值记录不存在，订单号={}", rechargeNo);
                return false;
            }

            // 4. 幂等性检查：如果订单已处理，直接返回成功
            if (rechargeRecord.getTradeStatus() != TradeStatusEnum.PENDING.getCode()) {
                log.info("充值回调处理: 订单已处理，状态={}, rechargeNo={}", rechargeRecord.getTradeStatus(), rechargeNo);
                return true;
            }

            // 5. 处理支付成功
            if (isPaymentSuccess(payStatus)) {
                // 更新充值记录状态
                rechargeRecord.setTradeStatus(TradeStatusEnum.SUCCESS.getCode()); // 充值成功
                rechargeRecord.setTradeCompleteTime(LocalDateTime.now());
                rechargeRecord.setUpdateTime(LocalDateTime.now());
                
                int updateResult = driverRechargeRecordMapper.updateById(rechargeRecord);
                if (updateResult <= 0) {
                    log.error("更新充值记录状态失败: rechargeNo={}", rechargeNo);
                    return false;
                }

                // 使用钱包服务更新余额
                Long driverId = rechargeRecord.getDriverId();
                // 生成唯一操作标识
                String operationId = UUID.randomUUID().toString();
                boolean success = walletService.rechargeBalance(driverId, rechargeRecord.getRechargeAmount(), rechargeRecord.getRechargeNo(), operationId);
                
                if (!success) {
                    log.error("充值余额失败，司机id:{}, rechargeNo={}", driverId, rechargeNo);
                    return false;
                }

                // 记录钱包交易日志
                recordWalletTransactionLog(rechargeRecord, driverId);

                log.info("充值回调处理成功: 订单号={}, driverId={}, amount={}", 
                        rechargeNo, driverId, rechargeRecord.getRechargeAmount());
                return true;
            } else {
                // 6. 处理支付失败
                rechargeRecord.setTradeStatus(TradeStatusEnum.FAILED.getCode()); // 充值失败
                rechargeRecord.setUpdateTime(LocalDateTime.now());
                
                int updateResult = driverRechargeRecordMapper.updateById(rechargeRecord);
                if (updateResult <= 0) {
                    log.error("更新充值记录状态失败: rechargeNo={}", rechargeNo);
                }

                log.info("充值回调处理失败: 订单号={}, 支付状态={}", rechargeNo, payStatus);
                return false;
            }
        } catch (Exception e) {
            log.error("充值回调处理异常: {}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * 解析回调数据
     */
    private CallbackInfo parseCallbackData(String channelCode, String callbackData) {
        log.info("开始解析回调数据: channelCode={}, callbackData={}", channelCode, callbackData);
        
        if (channelCode == null || channelCode.isEmpty()) {
            log.error("支付渠道为空");
            return null;
        }
        
        if (callbackData == null || callbackData.isEmpty()) {
            log.error("回调数据为空");
            return null;
        }
        
        CallbackInfo info = new CallbackInfo();
        
        try {
            // 根据支付渠道解析回调数据
            if ("ALI_PAY".equals(channelCode)) {
                // 解析支付宝回调数据
                info = parseAlipayCallbackData(callbackData);
            } else if ("WX_PAY".equals(channelCode)) {
                // 解析微信回调数据
                info = parseWechatPayCallbackData(callbackData);
            } else {
                log.error("不支持的支付渠道: {}", channelCode);
                return null;
            }
            
            if (info == null || info.getOrderNo() == null || info.getOrderNo().isEmpty()) {
                log.error("解析回调数据失败，订单号为空");
                return null;
            }
            
            log.info("解析回调数据成功: orderNo={}, status={}", info.getOrderNo(), info.getStatus());
            return info;
        } catch (Exception e) {
            log.error("解析回调数据异常: channelCode={}, error={}", channelCode, e.getMessage(), e);
            return null;
        }
    }

    /**
     * 解析支付宝回调数据
     */
    private CallbackInfo parseAlipayCallbackData(String callbackData) {
        CallbackInfo info = new CallbackInfo();
        
        try {
            // 实际实现：从JSON字符串中解析
            // 示例：使用JSON库解析
            // JSONObject jsonObject = JSON.parseObject(callbackData);
            // info.setOrderNo(jsonObject.getString("out_trade_no"));
            // info.setStatus(jsonObject.getString("trade_status"));
            
            // 临时模拟数据，后续替换为实际解析逻辑
            // 从回调数据中提取订单号和状态
            // 假设回调数据格式为：out_trade_no=RC123456&trade_status=SUCCESS
            if (callbackData.contains("out_trade_no=")) {
                int startIndex = callbackData.indexOf("out_trade_no=") + 13;
                int endIndex = callbackData.indexOf("&", startIndex);
                if (endIndex > startIndex) {
                    info.setOrderNo(callbackData.substring(startIndex, endIndex));
                } else {
                    info.setOrderNo(callbackData.substring(startIndex));
                }
            }
            
            if (callbackData.contains("trade_status=")) {
                int startIndex = callbackData.indexOf("trade_status=") + 13;
                String statusStr = callbackData.substring(startIndex);
                info.setStatus(statusStr);
            }
            
            // 如果解析失败，使用默认值
            if (info.getOrderNo() == null || info.getOrderNo().isEmpty()) {
                info.setOrderNo("RC" + System.currentTimeMillis());
            }
            if (info.getStatus() == null || info.getStatus().isEmpty()) {
                info.setStatus("SUCCESS");
            }
            
            return info;
        } catch (Exception e) {
            log.error("解析支付宝回调数据异常: error={}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * 解析微信回调数据
     */
    private CallbackInfo parseWechatPayCallbackData(String callbackData) {
        CallbackInfo info = new CallbackInfo();
        
        try {
            // 实际实现：从XML字符串中解析
            // 示例：使用XML库解析
            // Document doc = DocumentHelper.parseText(callbackData);
            // Element root = doc.getRootElement();
            // info.setOrderNo(root.elementText("out_trade_no"));
            // info.setStatus(root.elementText("result_code"));
            
            // 临时模拟数据，后续替换为实际解析逻辑
            // 假设回调数据格式为：<xml><out_trade_no>RC123456</out_trade_no><result_code>SUCCESS</result_code></xml>
            if (callbackData.contains("<out_trade_no>")) {
                int startIndex = callbackData.indexOf("<out_trade_no>") + 14;
                int endIndex = callbackData.indexOf("</out_trade_no>", startIndex);
                if (endIndex > startIndex) {
                    info.setOrderNo(callbackData.substring(startIndex, endIndex));
                }
            }
            
            if (callbackData.contains("<result_code>")) {
                int startIndex = callbackData.indexOf("<result_code>") + 13;
                int endIndex = callbackData.indexOf("</result_code>", startIndex);
                if (endIndex > startIndex) {
                    info.setStatus(callbackData.substring(startIndex, endIndex));
                }
            }
            
            // 如果解析失败，使用默认值
            if (info.getOrderNo() == null || info.getOrderNo().isEmpty()) {
                info.setOrderNo("RC" + System.currentTimeMillis());
            }
            if (info.getStatus() == null || info.getStatus().isEmpty()) {
                info.setStatus("SUCCESS");
            }
            
            return info;
        } catch (Exception e) {
            log.error("解析微信回调数据异常: error={}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * 检查支付是否成功
     */
    private boolean isPaymentSuccess(String payStatus) {
        return "SUCCESS".equals(payStatus) || "TRADE_SUCCESS".equals(payStatus) || "SUCCESS".equals(payStatus);
    }

    /**
     * 验证支付渠道是否合法
     */
    private boolean isValidChannel(String channelCode) {
        // 支持的支付渠道列表
        return "ALI_PAY".equals(channelCode) || "WX_PAY".equals(channelCode);
    }

    /**
     * 记录钱包交易日志
     */
    private void recordWalletTransactionLog(DriverRechargeRecord rechargeRecord, Long driverId) {
        DriverUser latestDriverUser = walletService.getDriverUser(driverId);
        if (latestDriverUser != null) {
            BigDecimal afterAmount = latestDriverUser.getWalletAmountTotal() != null ? latestDriverUser.getWalletAmountTotal() : BigDecimal.ZERO;
            BigDecimal frontAmount = afterAmount.subtract(rechargeRecord.getRechargeAmount());
            
            DriverWalletTransactionLog transactionLog = new DriverWalletTransactionLog();
            transactionLog.setDriverId(driverId);
            transactionLog.setAmount(rechargeRecord.getRechargeAmount());
            transactionLog.setFrontAmount(frontAmount);
            transactionLog.setAfterAmount(afterAmount);
            transactionLog.setTransactionType(0); // 0=充值
            transactionLog.setTransactionStatus(1); // 1=成功
            transactionLog.setRechargeNo(rechargeRecord.getRechargeNo());
            transactionLog.setCreateTime(LocalDateTime.now());
            transactionLog.setUpdateTime(LocalDateTime.now());
            
            try {
                walletTransactionService.saveTransactionLog(transactionLog);
                log.info("记录钱包交易日志成功: driverId={}, rechargeNo={}", driverId, rechargeRecord.getRechargeNo());
            } catch (Exception e) {
                log.error("记录钱包交易日志失败: {}", e.getMessage(), e);
                // 日志记录失败不影响主流程
            }
        }
    }

    /**
     * 回调信息封装
     */
    private static class CallbackInfo {
        private String orderNo;
        private String status;

        public String getOrderNo() {
            return orderNo;
        }

        public void setOrderNo(String orderNo) {
            this.orderNo = orderNo;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }
    }
    


}
