package com.dr.driver.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dr.driver.service.entity.DriverNfcRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * NFC打卡记录Mapper
 */
@Mapper
public interface DriverNfcRecordMapper extends BaseMapper<DriverNfcRecord> {
}