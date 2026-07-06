package com.dr.driver.app.controller;

import com.dr.driver.app.dto.LocationDTO;
import com.dr.driver.common.common.annotation.TokenRequired;
import com.dr.driver.common.common.dto.request.app.AppResult;
import com.dr.driver.common.common.enums.LocationTypeEnum;
import com.dr.driver.service.entity.Location;
import com.dr.driver.service.service.LocationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Tag(name = "地点管理")
@RestController
@RequestMapping("/location")
@RequiredArgsConstructor
public class AppLocationController {

    private final LocationService locationService;

    @GetMapping("/list")
    @Operation(summary = "获取地点列表（按类型分组）")
    public AppResult<Map<Integer, List<LocationDTO>>> list() {
        Map<Integer, List<Location>> locationsMap = locationService.listGroupByType();

        Map<Integer, List<LocationDTO>> result = new HashMap<>();
        for (Map.Entry<Integer, List<Location>> entry : locationsMap.entrySet()) {
            Integer type = entry.getKey();
            List<LocationDTO> dtoList = entry.getValue().stream().map(loc -> {
                LocationDTO dto = new LocationDTO();
                dto.setId(loc.getId());
                dto.setName(loc.getName());
                dto.setAddress(loc.getAddress());
                dto.setLongitude(loc.getLongitude());
                dto.setLatitude(loc.getLatitude());
                dto.setType(loc.getType());
                LocationTypeEnum typeEnum = LocationTypeEnum.fromCode(loc.getType());
                dto.setTypeName(typeEnum != null ? typeEnum.getDesc() : "其它");
                return dto;
            }).collect(Collectors.toList());
            result.put(type, dtoList);
        }

        return AppResult.success(result);
    }
}