package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.entity.Menu;
import com.celerix.blog.core.mapper.MenuMapper;
import com.celerix.blog.core.service.MenuService;
import com.celerix.blog.core.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 菜单权限表(Menu)表服务实现类
 *
 * @author celerix
 * @since 2025-11-27 22:01:06
 */
@Service("menuService")
@RequiredArgsConstructor
public class MenuServiceImpl extends ServiceImpl<MenuMapper, Menu> implements MenuService {

    @Override
    public Set<String> selectPermsByUserId(Long id) {
        // 如果是管理员，返回所有权限
        if(SecurityUtils.isAdmin()){
            LambdaQueryWrapper<Menu> wrapper = new LambdaQueryWrapper<>();
            wrapper.in(Menu::getMenuType, SystemConstants.MENU_TYPE_MENU,SystemConstants.MENU_TYPE_BUTTON);
            wrapper.eq(Menu::getStatus, SystemConstants.STATUS_NORMAL);
            Set<Menu> menus = new HashSet<>(list(wrapper));
            Set<String> perms = menus.stream()
                    .map(Menu::getPerms)
                    .collect(Collectors.toSet());
            return perms;
        }
        // 否则返回去所具有的权限
        return getBaseMapper().selectPermsByUserId(id);
    }

    public Set<Menu> selectRouterMenuTreeByUserId(Long userId) {
        MenuMapper menuMapper = getBaseMapper();
        Set<Menu> menus = null;
        // 判断是否是管理员
        if(SecurityUtils.isAdmin()){
            // 如果是 返回所有符合要求的Menu
            menus = menuMapper.selectAllRouterMenu();
        } // 否则 当前用户所具有的Menu
        else menus = menuMapper.selectRouterMenuByUserId(userId);
        // 构建tree
        return builderMenuTree(menus, 0L);
    }
    private Set<Menu> builderMenuTree(Set<Menu> menus, Long parentId) {
        Set<Menu> menuTree = menus.stream()
                .filter(menu -> menu.getParentId().equals(parentId))
                .map(menu -> menu.setChildren(getChildren(menu, menus)))
                .collect(Collectors.toSet());
        return menuTree;
    }
    /**
     * 获取存入参数的 子Menu集合
     * @param menu
     * @param menus
     * @return List<Menu>
     */
    private Set<Menu> getChildren(Menu menu, Set<Menu> menus) {
        Set<Menu> childrenList = menus.stream()
                .filter(m -> m.getParentId().equals(menu.getId()))
                .map(m->m.setChildren(getChildren(m,menus)))
                .collect(Collectors.toSet());
        return childrenList;
    }
}
