package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.domain.entity.Menu;
import com.celerix.blog.core.domain.entity.RoleMenu;
import com.celerix.blog.core.domain.vo.MenuTreeVo;
import com.celerix.blog.core.domain.vo.RoleMenuTreeVo;
import com.celerix.blog.core.mapper.MenuMapper;
import com.celerix.blog.core.mapper.RoleMenuMapper;
import com.celerix.blog.core.service.RoleMenuService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 角色和菜单关联表(RoleMenu)表服务实现类
 *
 * @author celerix
 * @since 2026-01-13 15:32:04
 */
@Service("roleMenuService")
@RequiredArgsConstructor
public class RoleMenuServiceImpl extends ServiceImpl<RoleMenuMapper, RoleMenu> implements RoleMenuService {

    private final RoleMenuMapper roleMenuMapper;
    private final MenuMapper menuMapper;

    @Override
    public RoleMenuTreeVo roleMenuTreeSelect(Long roleId) {

        // 1. 加载所有菜单（未删除 + 状态正常）
        List<Menu> menuList = menuMapper.selectAllMenus();

        // 2. 先将菜单构建为 parentId → children 映射，提高构建树效率
        List<MenuTreeVo> menuTree = buildMenuTreeOptimized(menuList);

        // 3. 查询角色已分配的菜单ID
        List<Long> checkedKeys = roleMenuMapper.selectMenuIdsByRoleId(roleId);

        // 4. 构建返回结构
        RoleMenuTreeVo vo = new RoleMenuTreeVo();
        vo.setMenus(menuTree);
        vo.setCheckedKeys(checkedKeys);

        return vo;
    }

    /**
     * 使用一次扫描构建 parentId → children 映射表，构建树的时间复杂度为 O(n)
     */
    private List<MenuTreeVo> buildMenuTreeOptimized(List<Menu> menuList) {

        // 1. 先转换为字典结构：id → MenuTreeVo
        Map<Long, MenuTreeVo> nodeMap = menuList.stream()
                .collect(Collectors.toMap(
                        Menu::getId,
                        m -> new MenuTreeVo(m.getId(), m.getMenuName(), /* children */ null)
                ));

        // 2. 使用 parentId 分组
        Map<Long, List<MenuTreeVo>> childrenMap = new HashMap<>();
        for (Menu menu : menuList) {
            Long pid = menu.getParentId() == null ? 0L : menu.getParentId();
            childrenMap.computeIfAbsent(pid, k -> new ArrayList<>()).add(nodeMap.get(menu.getId()));
        }

        // 3. 将 childrenMap 填入 nodeMap 节点对象
        nodeMap.values().forEach(node ->
                node.setChildren(childrenMap.getOrDefault(node.getId(), new ArrayList<>()))
        );

        // 4. 返回顶级节点（parentId = 0）
        return childrenMap.getOrDefault(0L, new ArrayList<>());
    }
}
