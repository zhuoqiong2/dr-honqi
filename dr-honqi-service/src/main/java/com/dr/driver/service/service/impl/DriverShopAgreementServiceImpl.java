package com.dr.driver.service.service.impl;

import com.dr.driver.service.entity.DriverShopAgreement;
import com.dr.driver.service.mapper.DriverShopAgreementMapper;
import com.dr.driver.service.service.DriverShopAgreementService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 司机-车行租车协议表 服务实现类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2025-11-03
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverShopAgreementServiceImpl extends ServiceImpl<DriverShopAgreementMapper, DriverShopAgreement> implements DriverShopAgreementService {

}
