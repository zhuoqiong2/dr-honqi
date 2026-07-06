package com.dr.honqi.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.honqi.service.entity.Location;
import java.util.List;
import java.util.Map;

public interface LocationService extends IService<Location> {
    Map<Integer, List<Location>> listGroupByType();
}
