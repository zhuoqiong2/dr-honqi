package com.dr.driver.service.service;

import com.dr.driver.service.entity.SysDict;
import com.baomidou.mybatisplus.extension.service.IService;

import java.math.BigDecimal;

/**
 * <p>
 * 系统字典表 服务类
 * </p>
 *
 * @author lizhuoqiong
 * @since 2026-01-28
 */
public interface SysDictService extends IService<SysDict> {

    /**
     * 根据字典编码获取字典值（字符串）
     * @param dictCode 字典编码
     * @return 字典值，如果不存在或未启用返回null
     */
    String getDictValue(String dictCode);

    /**
     * 根据字典编码获取字典值（整数）
     * @param dictCode 字典编码
     * @return 字典值整数，如果不存在或未启用返回null
     */
    Integer getDictValueInt(String dictCode);

    /**
     * 根据字典编码获取字典值（BigDecimal）
     * @param dictCode 字典编码
     * @return 字典值BigDecimal，如果不存在或未启用返回null
     */
    BigDecimal getDictValueBigDecimal(String dictCode);

    /**
     * 根据字典编码获取字典值（带默认值）
     * @param dictCode 字典编码
     * @param defaultValue 默认值
     * @return 字典值，如果不存在或未启用返回默认值
     */
    String getDictValue(String dictCode, String defaultValue);

    /**
     * 根据字典编码获取字典值（整数带默认值）
     * @param dictCode 字典编码
     * @param defaultValue 默认值
     * @return 字典值整数，如果不存在或未启用返回默认值
     */
    int getDictValueInt(String dictCode, int defaultValue);

    /**
     * 根据字典编码获取字典值（BigDecimal带默认值）
     * @param dictCode 字典编码
     * @param defaultValue 默认值
     * @return 字典值BigDecimal，如果不存在或未启用返回默认值
     */
    BigDecimal getDictValueBigDecimal(String dictCode, BigDecimal defaultValue);
}
