package com.dr.driver.app.controller;

import com.dr.driver.common.common.constant.SysDictCodeConstant;
import com.dr.driver.common.common.dto.request.app.AppResult;
import com.dr.driver.service.entity.SysDict;
import com.dr.driver.service.service.SysDictService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 字典表查询
 */
@Slf4j
@RestController
@RequestMapping("/dict")
@Tag(name = "字典管理")
@RequiredArgsConstructor
@Validated
public class AppDictController {

    private final SysDictService sysDictService;

    @Operation(summary = "根据code查询字典值")
    @GetMapping("/getByCode")
    public AppResult<Map<String, Object>> getDictByCode(@RequestParam String dictCode) {
        try {
            SysDict dict = sysDictService.lambdaQuery()
                    .eq(SysDict::getDictCode, dictCode)
                    .eq(SysDict::getStatus, 1)
                    .one();

            Map<String, Object> result = new HashMap<>();
            if (dict != null) {
                result.put("dictCode", dict.getDictCode());
                result.put("dictValue", dict.getDictValue());
                result.put("dictName", dict.getDictName());
                return AppResult.success(result);
            } else {
                return AppResult.fail(404, "字典不存在");
            }
        } catch (Exception e) {
            log.error("查询字典失败，dictCode: {}, error: {}", dictCode, e.getMessage());
            return AppResult.fail(500, "系统异常: " + e.getMessage());
        }
    }

}
