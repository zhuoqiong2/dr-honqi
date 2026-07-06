package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dr.driver.service.entity.SysDict;
import com.dr.driver.service.mapper.SysDictMapper;
import com.dr.driver.service.service.SysDictService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * <p>
 * 系统字典表 服务实现类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-28
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysDictServiceImpl extends ServiceImpl<SysDictMapper, SysDict> implements SysDictService {

    @Override
    public String getDictValue(String dictCode) {
        try {
            SysDict dict = this.getOne(new LambdaQueryWrapper<SysDict>()
                    .eq(SysDict::getDictCode, dictCode)
                    .eq(SysDict::getStatus, 1));
            return dict != null ? dict.getDictValue() : null;
        } catch (Exception e) {
            log.error("获取字典值失败，dictCode: {}, error: {}", dictCode, e.getMessage());
            return null;
        }
    }

    @Override
    public Integer getDictValueInt(String dictCode) {
        String value = getDictValue(dictCode);
        if (value == null) {
            return null;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            log.error("字典值转换为整数失败，dictCode: {}, value: {}", dictCode, value);
            return null;
        }
    }

    @Override
    public BigDecimal getDictValueBigDecimal(String dictCode) {
        String value = getDictValue(dictCode);
        if (value == null) {
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            log.error("字典值转换为BigDecimal失败，dictCode: {}, value: {}", dictCode, value);
            return null;
        }
    }

    @Override
    public String getDictValue(String dictCode, String defaultValue) {
        String value = getDictValue(dictCode);
        return value != null ? value : defaultValue;
    }

    @Override
    public int getDictValueInt(String dictCode, int defaultValue) {
        Integer value = getDictValueInt(dictCode);
        return value != null ? value : defaultValue;
    }

    @Override
    public BigDecimal getDictValueBigDecimal(String dictCode, BigDecimal defaultValue) {
        BigDecimal value = getDictValueBigDecimal(dictCode);
        return value != null ? value : defaultValue;
    }
}
