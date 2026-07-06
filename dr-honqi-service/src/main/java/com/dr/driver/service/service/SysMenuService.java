package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.service.entity.admin.SysMenu;

import java.util.List;

public interface SysMenuService extends IService<SysMenu> {

    List<SysMenu> getMenusByUserId(Long userId);

    List<SysMenu> buildMenuTree(List<SysMenu> menus);
}
