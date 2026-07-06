package com.dr.driver.service.service.impl;

import com.dr.driver.service.entity.CompanyInfo;
import com.dr.driver.service.mapper.CompanyInfoMapper;
import com.dr.driver.service.service.CompanyInfoService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 车队公司信息表 服务实现类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-13
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CompanyInfoServiceImpl extends ServiceImpl<CompanyInfoMapper, CompanyInfo> implements CompanyInfoService {


    private final CompanyInfoMapper companyInfoMapper;



}
