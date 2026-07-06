package com.dr.driver.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dr.driver.common.common.dto.DriverRwbTransactionLogPageDTO;
import com.dr.driver.service.entity.DriverRwbTransactionLog;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * RWB变动流水表 Mapper 接口
 */
public interface DriverRwbTransactionLogMapper extends BaseMapper<DriverRwbTransactionLog> {

    /**
     * 查询RWB账变记录分页列表
     */
    List<DriverRwbTransactionLog> selectPageList(@Param("pageDTO") DriverRwbTransactionLogPageDTO pageDTO,
                                                   @Param("offset") int offset,
                                                   @Param("limit") int limit);

    /**
     * 查询RWB账变记录总数
     */
    long selectCount(@Param("pageDTO") DriverRwbTransactionLogPageDTO pageDTO);
}