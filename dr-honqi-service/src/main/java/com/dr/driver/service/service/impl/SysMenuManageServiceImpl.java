package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.common.common.dto.request.admin.MenuCreateRequest;
import com.dr.driver.common.common.dto.request.admin.MenuQueryRequest;
import com.dr.driver.common.common.dto.request.admin.MenuUpdateRequest;
import com.dr.driver.common.common.enums.ResultCodeEnum;
import com.dr.driver.common.common.exception.BusinessException;
import com.dr.driver.service.entity.admin.SysMenu;
import com.dr.driver.service.mapper.SysMenuMapper;
import com.dr.driver.service.service.SysMenuManageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SysMenuManageServiceImpl extends ServiceImpl<SysMenuMapper, SysMenu> implements SysMenuManageService {

    @Override
    public List<SysMenu> queryMenus(MenuQueryRequest request) {
        LambdaQueryWrapper<SysMenu> wrapper = new LambdaQueryWrapper<>();
        
        if (request.getMenuName() != null && !request.getMenuName().trim().isEmpty()) {
            wrapper.like(SysMenu::getMenuName, request.getMenuName());
        }
        
        if (request.getParentId() != null) {
            wrapper.eq(SysMenu::getParentId, request.getParentId());
        }
        
        if (request.getIsShow() != null) {
            wrapper.eq(SysMenu::getIsShow, request.getIsShow());
        }
        
        wrapper.orderByAsc(SysMenu::getSort);
        
        return list(wrapper);
    }

    @Override
    @Transactional
    public SysMenu createMenu(MenuCreateRequest request) {
        SysMenu menu = new SysMenu();
        menu.setMenuName(request.getMenuName());
        menu.setMenuPath(request.getMenuPath());
        menu.setMenuIcon(request.getMenuIcon());
        menu.setParentId(request.getParentId());
        menu.setPermId(request.getPermId());
        menu.setSort(request.getSort());
        menu.setIsShow(request.getIsShow());
        menu.setCreateTime(LocalDateTime.now());
        menu.setUpdateTime(LocalDateTime.now());
        
        save(menu);
        log.info("创建菜单成功: {}", menu.getMenuName());
        
        return menu;
    }

    @Override
    @Transactional
    public SysMenu updateMenu(MenuUpdateRequest request) {
        SysMenu menu = getById(request.getMenuId());
        if (menu == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR);
        }
        
        if (request.getMenuName() != null) {
            menu.setMenuName(request.getMenuName());
        }
        if (request.getMenuPath() != null) {
            menu.setMenuPath(request.getMenuPath());
        }
        if (request.getMenuIcon() != null) {
            menu.setMenuIcon(request.getMenuIcon());
        }
        if (request.getParentId() != null) {
            menu.setParentId(request.getParentId());
        }
        if (request.getPermId() != null) {
            menu.setPermId(request.getPermId());
        }
        if (request.getSort() != null) {
            menu.setSort(request.getSort());
        }
        if (request.getIsShow() != null) {
            menu.setIsShow(request.getIsShow());
        }
        
        menu.setUpdateTime(LocalDateTime.now());
        updateById(menu);
        log.info("更新菜单成功: {}", menu.getMenuName());
        
        return menu;
    }

    @Override
    @Transactional
    public void deleteMenu(Long menuId) {
        SysMenu menu = getById(menuId);
        if (menu == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR);
        }
        
        LambdaQueryWrapper<SysMenu> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysMenu::getParentId, menuId);
        long childCount = count(wrapper);
        
        if (childCount > 0) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR);
        }
        
        removeById(menuId);
        log.info("删除菜单成功: {}", menu.getMenuName());
    }
}
