package com.dr.honqi.service.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.dr.honqi.common.common.dto.request.admin.MenuCreateRequest;
import com.dr.honqi.common.common.dto.request.admin.MenuQueryRequest;
import com.dr.honqi.common.common.dto.request.admin.MenuUpdateRequest;
import com.dr.honqi.service.entity.admin.SysMenu;

import java.util.List;

public interface SysMenuManageService extends IService<SysMenu> {

    List<SysMenu> queryMenus(MenuQueryRequest request);

    SysMenu createMenu(MenuCreateRequest request);

    SysMenu updateMenu(MenuUpdateRequest request);

    void deleteMenu(Long menuId);
}
