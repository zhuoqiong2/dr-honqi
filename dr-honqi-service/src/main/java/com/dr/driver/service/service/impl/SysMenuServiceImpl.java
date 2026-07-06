package com.dr.driver.service.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.dr.driver.service.entity.admin.MenuButton;
import com.dr.driver.service.entity.admin.SysMenu;
import com.dr.driver.service.entity.admin.SysPermission;
import com.dr.driver.service.mapper.SysMenuMapper;
import com.dr.driver.service.service.SysMenuService;
import com.dr.driver.service.service.SysPermissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SysMenuServiceImpl extends ServiceImpl<SysMenuMapper, SysMenu> implements SysMenuService {

    private final SysPermissionService sysPermissionService;

    @Override
    @Cacheable(value = "menus", key = "#userId", unless = "#result == null || #result.isEmpty()")
    public List<SysMenu> getMenusByUserId(Long userId) {
        List<SysPermission> permissions = sysPermissionService.getPermissionsByUserId(userId);

        List<Long> permIds = permissions.stream()
                .map(SysPermission::getId)
                .collect(Collectors.toList());

        if (permIds.isEmpty()) {
            return Collections.emptyList();
        }

        // 查询所有菜单数据，包括根菜单（perm_id为NULL）和子菜单（perm_id在权限ID列表中）
        List<SysMenu> menus = lambdaQuery()
                .and(i -> i.in(SysMenu::getPermId, permIds).or().isNull(SysMenu::getPermId))
                .eq(SysMenu::getIsShow, 1)
                .orderByAsc(SysMenu::getSort)
                .list();

        return buildMenuTree(menus);
    }

    @Override
    public List<SysMenu> buildMenuTree(List<SysMenu> menus) {
        List<SysMenu> rootMenus = new ArrayList<>();
        
        // 打印所有菜单的parentId，验证是否有根菜单
        log.debug("菜单总数: {}", menus.size());
        for (SysMenu menu : menus) {
            log.debug("菜单ID: {}, 名称: {}, 父菜单ID: {}", menu.getMenuId(), menu.getMenuName(), menu.getParentId());
        }

        for (SysMenu menu : menus) {
            if (menu.getParentId() == null || menu.getParentId() == 0) {
                rootMenus.add(menu);
            }
        }
        
        // 打印找到的根菜单数量
        log.debug("找到的根菜单数量: {}", rootMenus.size());
        
        // 构建菜单树，为每个菜单添加子菜单
        for (SysMenu rootMenu : rootMenus) {
            buildChildren(rootMenu, menus);
        }

        return rootMenus;
    }

    private void buildChildren(SysMenu parentMenu, List<SysMenu> allMenus) {
        List<SysMenu> children = new ArrayList<>();

        for (SysMenu menu : allMenus) {
            if (parentMenu.getMenuId().equals(menu.getParentId())) {
                // 为菜单添加操作按钮信息
                addMenuButtons(menu);
                children.add(menu);
                buildChildren(menu, allMenus);
            }
        }

        parentMenu.setChildren(children);
    }

    /**
     * 为菜单添加操作按钮信息
     * @param menu 菜单对象
     */
    private void addMenuButtons(SysMenu menu) {
        List<MenuButton> buttons = new ArrayList<>();
        String menuName = menu.getMenuName();
        
        // 添加列表按钮
        MenuButton listButton = new MenuButton();
        listButton.setButtonId(1L);
        listButton.setButtonName(menuName + "-列表");
        listButton.setButtonType("primary");
        listButton.setButtonIcon("list");
        listButton.setButtonPerm(menu.getMenuPath().substring(1).replace("/", ":") + ":list");
        listButton.setSort(1);
        listButton.setStatus(1);
        buttons.add(listButton);
        
        // 添加新增按钮
        MenuButton addButton = new MenuButton();
        addButton.setButtonId(2L);
        addButton.setButtonName(menuName + "-新增");
        addButton.setButtonType("success");
        addButton.setButtonIcon("plus");
        addButton.setButtonPerm(menu.getMenuPath().substring(1).replace("/", ":") + ":add");
        addButton.setSort(2);
        addButton.setStatus(1);
        buttons.add(addButton);
        
        // 添加编辑按钮
        MenuButton editButton = new MenuButton();
        editButton.setButtonId(3L);
        editButton.setButtonName(menuName + "-编辑");
        editButton.setButtonType("warning");
        editButton.setButtonIcon("edit");
        editButton.setButtonPerm(menu.getMenuPath().substring(1).replace("/", ":") + ":edit");
        editButton.setSort(3);
        editButton.setStatus(1);
        buttons.add(editButton);
        
        // 添加删除按钮
        MenuButton deleteButton = new MenuButton();
        deleteButton.setButtonId(4L);
        deleteButton.setButtonName(menuName + "-删除");
        deleteButton.setButtonType("danger");
        deleteButton.setButtonIcon("delete");
        deleteButton.setButtonPerm(menu.getMenuPath().substring(1).replace("/", ":") + ":delete");
        deleteButton.setSort(4);
        deleteButton.setStatus(1);
        buttons.add(deleteButton);
        
        menu.setButtons(buttons);
    }
}
