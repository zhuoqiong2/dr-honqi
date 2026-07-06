package com.dr.driver.admin.controller;

import com.dr.driver.admin.common.ApiResult;
import com.dr.driver.admin.dto.DriverRwaFaceComparisonRecordDTO;
import com.dr.driver.admin.dto.DriverRwaFaceComparisonRecordPageDTO;
import com.dr.driver.admin.dto.MatchStatusOption;
import com.dr.driver.service.entity.DriverRwaFaceComparisonRecord;
import com.dr.driver.service.service.DriverRwaFaceComparisonRecordService;
import com.dr.driver.common.common.dto.PageDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * RWA人脸比较记录管理控制器
 */
@Tag(name = "RWA人脸比较记录管理")
@RestController
@RequestMapping("/rwa-face-comparison")
@RequiredArgsConstructor
public class DriverRwaFaceComparisonRecordController {

    private final DriverRwaFaceComparisonRecordService recordService;

    @PostMapping("/list")
    @Operation(summary = "查询人脸比较记录列表")
    public ApiResult<IPage<DriverRwaFaceComparisonRecordDTO>> list(@RequestBody DriverRwaFaceComparisonRecordPageDTO pageDTO) {
        // 构建分页参数
        PageDTO<DriverRwaFaceComparisonRecord> queryDTO = new PageDTO<>();
        queryDTO.setPage(pageDTO.getPage());
        queryDTO.setPageSize(pageDTO.getPageSize());

        // 执行查询
        PageDTO<DriverRwaFaceComparisonRecord> result = recordService.pageQuery(
                queryDTO, 
                pageDTO.getVid(),
                pageDTO.getMatchStatus()
        );

        // 转换为DTO
        List<DriverRwaFaceComparisonRecordDTO> dtoList = result.getRecords().stream()
                .map(DriverRwaFaceComparisonRecordDTO::fromEntity)
                .collect(Collectors.toList());

        // 构建返回结果
        Page<DriverRwaFaceComparisonRecordDTO> pageResult = new Page<>();
        pageResult.setCurrent(result.getPage());
        pageResult.setSize(result.getPageSize());
        pageResult.setTotal(result.getTotal());
        pageResult.setRecords(dtoList);

        return ApiResult.success(pageResult);
    }

    @GetMapping("/match-status-list")
    @Operation(summary = "获取匹配状态列表")
    public ApiResult<List<MatchStatusOption>> getMatchStatusList() {
        List<MatchStatusOption> options = new ArrayList<>();
        options.add(new MatchStatusOption(0, "未匹配"));
        options.add(new MatchStatusOption(1, "匹配成功"));
        options.add(new MatchStatusOption(2, "匹配失败"));
        return ApiResult.success(options);
    }
}
