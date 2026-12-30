package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.convert.MenuConverter;
import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.AddMenuDto;
import com.celerix.blog.core.domain.dto.UpdateMenuDto;
import com.celerix.blog.core.domain.entity.Menu;
import com.celerix.blog.core.domain.entity.RoleMenu;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.exception.SystemException;
import com.celerix.blog.core.mapper.MenuMapper;
import com.celerix.blog.core.mapper.RoleMenuMapper;
import com.celerix.blog.core.service.MenuService;
import com.celerix.blog.core.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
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

    private final MenuConverter menuConverter;
    private final MenuMapper menuMapper;
    private final RoleMenuMapper roleMenuMapper;

    @Override
    public Set<Menu> selectMenuList(String menuName, String status) {
        LambdaQueryWrapper<Menu> queryWrapper = new LambdaQueryWrapper<>();
        // 1. 动态 SQL：如果有名字就模糊查，有状态就精确查
        queryWrapper.like(StringUtils.hasText(menuName), Menu::getMenuName, menuName);
        queryWrapper.eq(StringUtils.hasText(status), Menu::getStatus, status);
        // 2. 排序：先按父ID排序，再按OrderNum排序 (这样列表展示更有序)
        queryWrapper.orderByAsc(Menu::getParentId, Menu::getOrderNum);

        return new HashSet<>(list(queryWrapper));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteMenu(Long menuId) {
        // 【面试考点】删除之前必须校验：是否存在子菜单？
        if (hasChild(menuId)) {
            // 如果有子菜单，抛出异常，阻止删除
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "存在子菜单不允许删除");
        }
        // 2. 删除角色菜单关系记录
        roleMenuMapper.delete(Wrappers.<RoleMenu>lambdaQuery().eq(RoleMenu::getMenuId, menuId));

        // 3. 逻辑删除菜单
        return removeById(menuId);
    }

    @Override
    public Set<Menu> selectTreeSelect() {
        List<Menu> allMenus = getBaseMapper().selectAllMenus();
        Set<Menu> menus = new HashSet<>(allMenus);
        return builderMenuTree(menus, 0L);
    }

    @Override
    public boolean save(AddMenuDto addMenuDto) {
        Menu menu = menuConverter.toMenu(addMenuDto);
        return save(menu);
    }

    @Override
    public boolean updateById(UpdateMenuDto updateMenuDto) {
        // 上级菜单不能选择自己
        if(Objects.equals(updateMenuDto.getId(), updateMenuDto.getParentId())){
            return false;
        }
        Menu menu = menuConverter.toMenu(updateMenuDto);
        updateById(menu);
        return true;
    }

    /**
     * 辅助方法：判断是否有子菜单
     */
    private boolean hasChild(Long menuId) {
        LambdaQueryWrapper<Menu> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Menu::getParentId, menuId);
        return count(queryWrapper) > 0;
    }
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
