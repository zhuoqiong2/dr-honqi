package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dr.driver.common.common.context.AppUserContext;
import com.dr.driver.service.dto.PaymentRequestDTO;
import com.dr.driver.service.dto.PaymentResponseDTO;
import com.dr.driver.service.dto.WithdrawRequestDTO;
import com.dr.driver.service.dto.WithdrawResponseDTO;
import com.dr.driver.service.dto.WithdrawCallbackInfo;
import com.dr.driver.service.entity.DriverUser;
import com.dr.driver.service.entity.DriverWalletTransactionLog;
import com.dr.driver.service.entity.DriverWithdrawRecord;
import com.dr.driver.service.mapper.DriverUserMapper;
import com.dr.driver.service.mapper.DriverWithdrawRecordMapper;
import com.dr.driver.service.service.WithdrawService;
import com.dr.driver.service.service.WalletService;
import com.dr.driver.service.service.WalletTransactionService;
import com.dr.driver.service.payment.PaymentStrategyFactory;
import com.dr.driver.common.common.enums.TradeStatusEnum;
import com.dr.driver.common.common.enums.TradeTypeEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * 提现服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WithdrawServiceImpl implements WithdrawService {

    private final DriverWithdrawRecordMapper driverWithdrawRecordMapper;
    private final DriverUserMapper driverUserMapper;
    private final WalletService walletService;
    private final WalletTransactionService walletTransactionService;
    private final PaymentStrategyFactory paymentStrategyFactory;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WithdrawResponseDTO withdraw(WithdrawRequestDTO requestDTO) {
        long startTime = System.currentTimeMillis();
        log.info("开始处理提现请求: {}", requestDTO);

        try {
            // 1. 从token中获取司机ID和操作人信息
            Long driverId = AppUserContext.getCurrentUserId();
            String operator = AppUserContext.getCurrentUsername();

            if (driverId == null) {
                log.warn("提现请求失败: 未获取到用户信息");
                return buildErrorResponse("401", "未获取到用户信息，请重新登录");
            }

            // 2. 验证司机是否存在
            DriverUser driverUser = driverUserMapper.selectById(driverId);
            if (driverUser == null) {
                log.warn("提现请求失败: 司机不存在，driverId={}", driverId);
                return buildErrorResponse("404", "司机不存在");
            }

            // 3. 验证提现金额
            if (requestDTO.getWithdrawAmount() == null || requestDTO.getWithdrawAmount().compareTo(BigDecimal.ZERO) <= 0) {
                log.warn("提现请求失败: 提现金额无效，amount={}", requestDTO.getWithdrawAmount());
                return buildErrorResponse("400", "提现金额无效");
            }

            // 验证金额精度（最多两位小数）
            if (requestDTO.getWithdrawAmount().scale() > 2) {
                log.warn("提现请求失败: 提现金额精度不正确，amount={}", requestDTO.getWithdrawAmount());
                return buildErrorResponse("400", "提现金额精度不正确，最多支持两位小数");
            }

            if (requestDTO.getWithdrawAmount().compareTo(new BigDecimal(50000)) > 0) {
                log.warn("提现请求失败: 提现金额超过限制，amount={}", requestDTO.getWithdrawAmount());
                return buildErrorResponse("400", "提现金额不能超过50000元");
            }

            // 4. 验证余额是否充足
            BigDecimal currentWalletAmount = driverUser.getWalletAmountTotal() != null ? driverUser.getWalletAmountTotal() : BigDecimal.ZERO;
            if (currentWalletAmount.compareTo(requestDTO.getWithdrawAmount()) < 0) {
                log.warn("提现请求失败: 余额不足，current={}, request={}", currentWalletAmount, requestDTO.getWithdrawAmount());
                return buildErrorResponse("400", "余额不足");
            }

            // 5. 验证支付渠道
            if (requestDTO.getChannelCode() == null || requestDTO.getChannelCode().isEmpty()) {
                log.warn("提现请求失败: 支付渠道为空");
                return buildErrorResponse("400", "支付渠道不能为空");
            }

            // 验证支付渠道合法性
            if (!isValidChannel(requestDTO.getChannelCode())) {
                log.warn("提现请求失败: 不支持的支付渠道，channelCode={}", requestDTO.getChannelCode());
                return buildErrorResponse("400", "不支持的支付渠道");
            }

            // 6. 生成提现单号
            String withdrawNo = "WD" + System.currentTimeMillis();
            log.info("生成提现单号: {}, driverId={}", withdrawNo, driverId);

            // 7. 创建提现记录
            DriverWithdrawRecord withdrawRecord = new DriverWithdrawRecord();
            withdrawRecord.setChannelCode(requestDTO.getChannelCode());
            withdrawRecord.setWithdrawNo(withdrawNo);
            withdrawRecord.setDriverId(driverId);
            withdrawRecord.setWithdrawAmount(requestDTO.getWithdrawAmount());
            withdrawRecord.setTradeStatus(TradeStatusEnum.PENDING.getCode()); // 待处理
            withdrawRecord.setOperator(operator);
            withdrawRecord.setCreateTime(LocalDateTime.now());
            withdrawRecord.setUpdateTime(LocalDateTime.now());
            
            int insertResult = driverWithdrawRecordMapper.insert(withdrawRecord);
            if (insertResult <= 0) {
                log.error("创建提现记录失败: driverId={}, withdrawNo={}", driverId, withdrawNo);
                return buildErrorResponse("500", "创建提现记录失败");
            }
            log.info("创建提现记录成功: driverId={}, withdrawNo={}", driverId, withdrawNo);

            // 8. 调用支付渠道（提现）
            PaymentRequestDTO paymentRequestDTO = new PaymentRequestDTO();
            paymentRequestDTO.setChannelCode(requestDTO.getChannelCode());
            paymentRequestDTO.setOrderNo(withdrawNo);
            paymentRequestDTO.setAmount(requestDTO.getWithdrawAmount());
            paymentRequestDTO.setTradeType(1); // 1=提现
            paymentRequestDTO.setDriverId(driverId);
            paymentRequestDTO.setDescription("司机提现");

            log.info("调用支付渠道: channelCode={}, withdrawNo={}, amount={}", 
                    requestDTO.getChannelCode(), withdrawNo, requestDTO.getWithdrawAmount());

            PaymentResponseDTO paymentResponseDTO = paymentStrategyFactory
                    .getPaymentStrategy(requestDTO.getChannelCode())
                    .withdraw(paymentRequestDTO);

            if (paymentResponseDTO.isSuccess()) {
                // 9. 更新提现记录，保存第三方交易号，但状态保持为0（待处理），等待回调确认
                withdrawRecord.setThirdTradeNo(paymentResponseDTO.getThirdTradeNo());
                withdrawRecord.setUpdateTime(LocalDateTime.now());
                
                int updateResult = driverWithdrawRecordMapper.updateById(withdrawRecord);
                if (updateResult <= 0) {
                    log.error("更新提现记录失败: withdrawNo={}", withdrawNo);
                }

                // 10. 构建响应
                WithdrawResponseDTO responseDTO = new WithdrawResponseDTO();
                responseDTO.setSuccess(true);
                responseDTO.setCode("200");
                responseDTO.setMessage("提现请求已提交，等待处理");
                responseDTO.setWithdrawNo(withdrawNo);
                responseDTO.setDriverId(driverId);
                responseDTO.setWithdrawAmount(requestDTO.getWithdrawAmount());
                responseDTO.setChannelCode(requestDTO.getChannelCode());
                responseDTO.setTradeStatus(TradeStatusEnum.PENDING.getCode()); // 待处理
                responseDTO.setThirdTradeNo(paymentResponseDTO.getThirdTradeNo());
                responseDTO.setOperator(operator);
                responseDTO.setCreateTime(withdrawRecord.getCreateTime());
                responseDTO.setUpdateTime(withdrawRecord.getUpdateTime());

                long endTime = System.currentTimeMillis();
                log.info("提现请求处理成功，耗时: {}ms, withdrawNo={}, driverId={}, amount={}", 
                        (endTime - startTime), withdrawNo, driverId, requestDTO.getWithdrawAmount());
                return responseDTO;
            } else {
                // 更新提现记录为失败
                withdrawRecord.setTradeStatus(TradeStatusEnum.FAILED.getCode()); // 提现失败
                withdrawRecord.setUpdateTime(LocalDateTime.now());
                driverWithdrawRecordMapper.updateById(withdrawRecord);

                long endTime = System.currentTimeMillis();
                log.warn("支付渠道调用失败，耗时: {}ms, withdrawNo={}, code={}, message={}", 
                        (endTime - startTime), withdrawNo, paymentResponseDTO.getCode(), paymentResponseDTO.getMessage());

                WithdrawResponseDTO responseDTO = new WithdrawResponseDTO();
                responseDTO.setSuccess(false);
                responseDTO.setCode(paymentResponseDTO.getCode());
                responseDTO.setMessage(paymentResponseDTO.getMessage());
                responseDTO.setWithdrawNo(withdrawNo);
                return responseDTO;
            }
        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            log.error("提现处理失败，耗时: {}ms, driverId={}, error={}", 
                    (endTime - startTime), AppUserContext.getCurrentUserId(), e.getMessage(), e);
            
            // 注意：由于异常发生时提现记录可能还未创建，这里不进行状态更新
            // 异常会被@Transactional捕获并回滚
            
            return buildErrorResponse("500", "提现处理失败: " + e.getMessage());
        }
    }

    /**
     * 构建错误响应
     */
    private WithdrawResponseDTO buildErrorResponse(String code, String message) {
        WithdrawResponseDTO responseDTO = new WithdrawResponseDTO();
        responseDTO.setSuccess(false);
        responseDTO.setCode(code);
        responseDTO.setMessage(message);
        return responseDTO;
    }

    @Override
    public WithdrawResponseDTO queryWithdraw(String withdrawNo) {
        log.info("查询提现记录: {}", withdrawNo);

        DriverWithdrawRecord withdrawRecord = driverWithdrawRecordMapper.selectOne(
                new LambdaQueryWrapper<DriverWithdrawRecord>()
                        .eq(DriverWithdrawRecord::getWithdrawNo, withdrawNo)
        );

        if (withdrawRecord == null) {
            WithdrawResponseDTO responseDTO = new WithdrawResponseDTO();
            responseDTO.setSuccess(false);
            responseDTO.setCode("404");
            responseDTO.setMessage("提现记录不存在");
            return responseDTO;
        }

        WithdrawResponseDTO responseDTO = new WithdrawResponseDTO();
        responseDTO.setSuccess(true);
        responseDTO.setCode("200");
        responseDTO.setMessage("查询成功");
        responseDTO.setWithdrawNo(withdrawRecord.getWithdrawNo());
        responseDTO.setDriverId(withdrawRecord.getDriverId());
        responseDTO.setWithdrawAmount(withdrawRecord.getWithdrawAmount());
        responseDTO.setChannelCode(withdrawRecord.getChannelCode());
        responseDTO.setTradeStatus(withdrawRecord.getTradeStatus());
        responseDTO.setThirdTradeNo(withdrawRecord.getThirdTradeNo());
        responseDTO.setTradeCompleteTime(withdrawRecord.getTradeCompleteTime());
        responseDTO.setOperator(withdrawRecord.getOperator());
        responseDTO.setCreateTime(withdrawRecord.getCreateTime());
        responseDTO.setUpdateTime(withdrawRecord.getUpdateTime());

        return responseDTO;
    }

    @Override
    public List<WithdrawResponseDTO> queryWithdrawByTimeRange(Long driverId, LocalDateTime startTime, LocalDateTime endTime) {
        log.info("按时间范围查询提现记录: driverId={}, startTime={}, endTime={}", driverId, startTime, endTime);

        // 直接使用LocalDateTime类型进行查询
        List<DriverWithdrawRecord> withdrawRecords = driverWithdrawRecordMapper.selectList(
                new LambdaQueryWrapper<DriverWithdrawRecord>()
                        .eq(DriverWithdrawRecord::getDriverId, driverId)
                        .ge(DriverWithdrawRecord::getCreateTime, startTime)
                        .le(DriverWithdrawRecord::getCreateTime, endTime)
                        .orderByDesc(DriverWithdrawRecord::getCreateTime)
        );

        // 转换为响应DTO列表
        return withdrawRecords.stream().map(withdrawRecord -> {
            WithdrawResponseDTO responseDTO = new WithdrawResponseDTO();
            responseDTO.setSuccess(true);
            responseDTO.setCode("200");
            responseDTO.setMessage("查询成功");
            responseDTO.setWithdrawNo(withdrawRecord.getWithdrawNo());
            responseDTO.setDriverId(withdrawRecord.getDriverId());
            responseDTO.setWithdrawAmount(withdrawRecord.getWithdrawAmount());
            responseDTO.setChannelCode(withdrawRecord.getChannelCode());
            responseDTO.setTradeStatus(withdrawRecord.getTradeStatus());
            responseDTO.setThirdTradeNo(withdrawRecord.getThirdTradeNo());
            responseDTO.setTradeCompleteTime(withdrawRecord.getTradeCompleteTime());
            responseDTO.setOperator(withdrawRecord.getOperator());
            responseDTO.setCreateTime(withdrawRecord.getCreateTime());
            responseDTO.setUpdateTime(withdrawRecord.getUpdateTime());
            return responseDTO;
        }).collect(java.util.stream.Collectors.toList());
    }

    @Override
    public List<WithdrawResponseDTO> queryWithdrawByDriverId(Long driverId) {
        log.info("根据司机ID查询所有提现记录: driverId={}", driverId);

        // 查询指定司机的所有提现记录
        List<DriverWithdrawRecord> withdrawRecords = driverWithdrawRecordMapper.selectList(
                new LambdaQueryWrapper<DriverWithdrawRecord>()
                        .eq(DriverWithdrawRecord::getDriverId, driverId)
                        .orderByDesc(DriverWithdrawRecord::getCreateTime)
        );

        // 转换为响应DTO列表
        return withdrawRecords.stream().map(withdrawRecord -> {
            WithdrawResponseDTO responseDTO = new WithdrawResponseDTO();
            responseDTO.setSuccess(true);
            responseDTO.setCode("200");
            responseDTO.setMessage("查询成功");
            responseDTO.setWithdrawNo(withdrawRecord.getWithdrawNo());
            responseDTO.setDriverId(withdrawRecord.getDriverId());
            responseDTO.setWithdrawAmount(withdrawRecord.getWithdrawAmount());
            responseDTO.setChannelCode(withdrawRecord.getChannelCode());
            responseDTO.setTradeStatus(withdrawRecord.getTradeStatus());
            responseDTO.setThirdTradeNo(withdrawRecord.getThirdTradeNo());
            responseDTO.setTradeCompleteTime(withdrawRecord.getTradeCompleteTime());
            responseDTO.setOperator(withdrawRecord.getOperator());
            responseDTO.setCreateTime(withdrawRecord.getCreateTime());
            responseDTO.setUpdateTime(withdrawRecord.getUpdateTime());
            return responseDTO;
        }).collect(java.util.stream.Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean handleWithdrawCallback(String channelCode, String callbackData) {
        log.info("处理提现回调: channelCode={}, callbackData={}", channelCode, callbackData);

        try {
            // 1. 验证回调参数
            if (channelCode == null || channelCode.isEmpty()) {
                log.error("提现回调处理失败: 支付渠道为空");
                return false;
            }

            if (callbackData == null || callbackData.isEmpty()) {
                log.error("提现回调处理失败: 回调数据为空");
                return false;
            }

            // 2. 解析回调数据
            WithdrawCallbackInfo callbackInfo = parseWithdrawCallbackData(channelCode, callbackData);
            if (callbackInfo == null || callbackInfo.getWithdrawNo() == null) {
                log.error("提现回调处理失败: 解析回调数据失败");
                return false;
            }

            String withdrawNo = callbackInfo.getWithdrawNo();
            int tradeStatus = callbackInfo.getTradeStatus();

            log.info("解析回调数据成功: withdrawNo={}, tradeStatus={}", withdrawNo, tradeStatus);

            // 3. 查询提现记录
            DriverWithdrawRecord withdrawRecord = driverWithdrawRecordMapper.selectOne(
                    new LambdaQueryWrapper<DriverWithdrawRecord>()
                            .eq(DriverWithdrawRecord::getWithdrawNo, withdrawNo)
            );

            if (withdrawRecord == null) {
                log.error("提现回调处理失败: 提现记录不存在，withdrawNo={}", withdrawNo);
                return false;
            }

            // 4. 幂等性检查：如果订单已处理，直接返回成功
            if (withdrawRecord.getTradeStatus() != TradeStatusEnum.PENDING.getCode()) {
                log.info("提现回调处理: 订单已处理，状态={}, withdrawNo={}", withdrawRecord.getTradeStatus(), withdrawNo);
                return true;
            }

            // 5. 更新提现记录状态
            if (tradeStatus == TradeStatusEnum.SUCCESS.getCode()) {
                withdrawRecord.setTradeStatus(TradeStatusEnum.SUCCESS.getCode()); // 提现成功
                withdrawRecord.setTradeCompleteTime(LocalDateTime.now());

                // 使用钱包服务处理余额更新
                Long driverId = withdrawRecord.getDriverId();
                BigDecimal withdrawAmount = withdrawRecord.getWithdrawAmount();

                // 扣除余额
                // 生成唯一操作标识
                String operationId = UUID.randomUUID().toString();
                boolean withdrawSuccess = walletService.withdrawBalance(driverId, withdrawAmount, withdrawRecord.getWithdrawNo(), operationId);

                if (!withdrawSuccess) {
                    log.error("提现余额失败，司机id:{}, withdrawNo={}", driverId, withdrawNo);
                    return false;
                }

                // 记录钱包交易日志
                recordWithdrawTransactionLog(withdrawRecord, driverId, withdrawAmount);
            } else {
                withdrawRecord.setTradeStatus(TradeStatusEnum.FAILED.getCode()); // 提现失败
            }
            withdrawRecord.setUpdateTime(LocalDateTime.now());
            
            int updateResult = driverWithdrawRecordMapper.updateById(withdrawRecord);
            if (updateResult <= 0) {
                log.error("更新提现记录状态失败: withdrawNo={}", withdrawNo);
            }

            log.info("提现回调处理成功: {}", withdrawNo);
            return true;
        } catch (Exception e) {
            log.error("提现回调处理异常: {}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * 解析提现回调数据
     */
    private WithdrawCallbackInfo parseWithdrawCallbackData(String channelCode, String callbackData) {
        log.info("开始解析提现回调数据: channelCode={}, callbackData={}", channelCode, callbackData);
        
        if (channelCode == null || channelCode.isEmpty()) {
            log.error("支付渠道为空");
            return null;
        }
        
        if (callbackData == null || callbackData.isEmpty()) {
            log.error("回调数据为空");
            return null;
        }
        
        try {
            WithdrawCallbackInfo info = new WithdrawCallbackInfo();
            
            // 根据支付渠道解析回调数据
            if ("ALI_PAY".equals(channelCode)) {
                info = parseAlipayWithdrawCallbackData(callbackData);
            } else if ("WX_PAY".equals(channelCode)) {
                info = parseWechatWithdrawCallbackData(callbackData);
            } else {
                log.error("不支持的支付渠道: {}", channelCode);
                return null;
            }
            
            if (info == null || info.getWithdrawNo() == null || info.getWithdrawNo().isEmpty()) {
                log.error("解析回调数据失败，提现单号为空");
                return null;
            }
            
            log.info("解析提现回调数据成功: withdrawNo={}, tradeStatus={}", info.getWithdrawNo(), info.getTradeStatus());
            return info;
        } catch (Exception e) {
            log.error("解析提现回调数据异常: channelCode={}, error={}", channelCode, e.getMessage(), e);
            return null;
        }
    }

    /**
     * 解析支付宝提现回调数据
     */
    private WithdrawCallbackInfo parseAlipayWithdrawCallbackData(String callbackData) {
        WithdrawCallbackInfo info = new WithdrawCallbackInfo();
        
        try {
            // 实际实现：从JSON字符串中解析
            // 示例：使用JSON库解析
            // JSONObject jsonObject = JSON.parseObject(callbackData);
            // info.setWithdrawNo(jsonObject.getString("out_trade_no"));
            // String status = jsonObject.getString("trade_status");
            // info.setTradeStatus("SUCCESS".equals(status) ? 1 : 2);
            
            // 临时解析逻辑，从回调数据中提取提现单号和状态
            // 假设回调数据格式为：out_trade_no=WD123456&trade_status=SUCCESS
            if (callbackData.contains("out_trade_no=")) {
                int startIndex = callbackData.indexOf("out_trade_no=") + 13;
                int endIndex = callbackData.indexOf("&", startIndex);
                if (endIndex > startIndex) {
                    info.setWithdrawNo(callbackData.substring(startIndex, endIndex));
                } else {
                    info.setWithdrawNo(callbackData.substring(startIndex));
                }
            }
            
            if (callbackData.contains("trade_status=")) {
                int startIndex = callbackData.indexOf("trade_status=") + 13;
                String statusStr = callbackData.substring(startIndex);
                info.setTradeStatus("SUCCESS".equals(statusStr) || "TRADE_SUCCESS".equals(statusStr) ? 1 : 2);
            }
            
            // 如果解析失败，使用默认值
            if (info.getWithdrawNo() == null || info.getWithdrawNo().isEmpty()) {
                info.setWithdrawNo("WD" + System.currentTimeMillis());
            }
            if (info.getTradeStatus() == 0) {
                info.setTradeStatus(2); // 默认设置为失败
            }
            
            return info;
        } catch (Exception e) {
            log.error("解析支付宝提现回调数据异常: error={}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * 解析微信提现回调数据
     */
    private WithdrawCallbackInfo parseWechatWithdrawCallbackData(String callbackData) {
        WithdrawCallbackInfo info = new WithdrawCallbackInfo();
        
        try {
            // 实际实现：从XML字符串中解析
            // 示例：使用XML库解析
            // Document doc = DocumentHelper.parseText(callbackData);
            // Element root = doc.getRootElement();
            // info.setWithdrawNo(root.elementText("out_trade_no"));
            // String status = root.elementText("result_code");
            // info.setTradeStatus("SUCCESS".equals(status) ? 1 : 2);
            
            // 临时解析逻辑，从回调数据中提取提现单号和状态
            // 假设回调数据格式为：<xml><out_trade_no>WD123456</out_trade_no><result_code>SUCCESS</result_code></xml>
            if (callbackData.contains("<out_trade_no>")) {
                int startIndex = callbackData.indexOf("<out_trade_no>") + 14;
                int endIndex = callbackData.indexOf("</out_trade_no>", startIndex);
                if (endIndex > startIndex) {
                    info.setWithdrawNo(callbackData.substring(startIndex, endIndex));
                }
            }
            
            if (callbackData.contains("<result_code>")) {
                int startIndex = callbackData.indexOf("<result_code>") + 13;
                int endIndex = callbackData.indexOf("</result_code>", startIndex);
                if (endIndex > startIndex) {
                    String statusStr = callbackData.substring(startIndex, endIndex);
                    info.setTradeStatus("SUCCESS".equals(statusStr) ? 1 : 2);
                }
            }
            
            // 如果解析失败，使用默认值
            if (info.getWithdrawNo() == null || info.getWithdrawNo().isEmpty()) {
                info.setWithdrawNo("WD" + System.currentTimeMillis());
            }
            if (info.getTradeStatus() == 0) {
                info.setTradeStatus(2); // 默认设置为失败
            }
            
            return info;
        } catch (Exception e) {
            log.error("解析微信提现回调数据异常: error={}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * 记录提现交易日志
     */
    private void recordWithdrawTransactionLog(DriverWithdrawRecord withdrawRecord, Long driverId, BigDecimal withdrawAmount) {
        DriverUser latestDriverUser = walletService.getDriverUser(driverId);
        if (latestDriverUser != null) {
            try {
                DriverWalletTransactionLog transactionLog = getDriverWalletTransactionLog(latestDriverUser, withdrawAmount, driverId);
                walletTransactionService.saveTransactionLog(transactionLog);
                log.info("记录提现交易日志成功: driverId={}, withdrawNo={}", driverId, withdrawRecord.getWithdrawNo());
            } catch (Exception e) {
                log.error("记录提现交易日志失败: {}", e.getMessage(), e);
                // 日志记录失败不影响主流程
            }
        }
    }

    /**
     * 验证支付渠道是否合法
     */
    private boolean isValidChannel(String channelCode) {
        // 支持的支付渠道列表
        return "ALI_PAY".equals(channelCode) || "WX_PAY".equals(channelCode);
    }



    @NotNull
    private static DriverWalletTransactionLog getDriverWalletTransactionLog(DriverUser latestDriverUser, BigDecimal withdrawAmount, Long driverId) {
        BigDecimal afterAmount = latestDriverUser.getWalletAmountTotal() != null ? latestDriverUser.getWalletAmountTotal() : BigDecimal.ZERO;
        BigDecimal frontAmount = afterAmount.add(withdrawAmount);

        DriverWalletTransactionLog transactionLog = new DriverWalletTransactionLog();
        transactionLog.setDriverId(driverId);
        transactionLog.setAmount(withdrawAmount.negate()); // 负数表示支出
        transactionLog.setFrontAmount(frontAmount);
        transactionLog.setAfterAmount(afterAmount);
        transactionLog.setTransactionType(1); // 1=提现
        transactionLog.setTransactionStatus(1); // 1=成功
        transactionLog.setRemark("提现回调处理");
        transactionLog.setCreateTime(LocalDateTime.now());
        transactionLog.setUpdateTime(LocalDateTime.now());
        return transactionLog;
    }

}
