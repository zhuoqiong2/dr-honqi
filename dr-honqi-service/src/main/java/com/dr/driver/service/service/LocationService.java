package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.service.entity.Location;
import java.util.List;
import java.util.Map;

public interface LocationService extends IService<Location> {
    Map<Integer, List<Location>> listGroupByType();
}
