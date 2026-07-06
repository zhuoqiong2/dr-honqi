package com.dr.driver.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.driver.common.common.dto.request.admin.MenuCreateRequest;
import com.dr.driver.common.common.dto.request.admin.MenuQueryRequest;
import com.dr.driver.common.common.dto.request.admin.MenuUpdateRequest;
import com.dr.driver.service.entity.admin.SysMenu;

import java.util.List;

public interface SysMenuManageService extends IService<SysMenu> {

    List<SysMenu> queryMenus(MenuQueryRequest request);

    SysMenu createMenu(MenuCreateRequest request);

    SysMenu updateMenu(MenuUpdateRequest request);

    void deleteMenu(Long menuId);
}
