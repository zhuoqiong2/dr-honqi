package com.dr.honqi.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.honqi.service.entity.Location;
import com.dr.honqi.service.mapper.LocationMapper;
import com.dr.honqi.service.service.LocationService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class LocationServiceImpl extends ServiceImpl<LocationMapper, Location> implements LocationService {

    @Override
    public Map<Integer, List<Location>> listGroupByType() {
        LambdaQueryWrapper<Location> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Location::getIsActive, 1).orderByAsc(Location::getType);
        List<Location> locations = this.list(wrapper);
        return locations.stream().collect(Collectors.groupingBy(Location::getType));
    }
}