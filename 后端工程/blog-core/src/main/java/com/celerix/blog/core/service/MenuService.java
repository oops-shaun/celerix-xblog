package com.celerix.blog.core.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.celerix.blog.core.domain.dto.AddMenuDto;
import com.celerix.blog.core.domain.dto.UpdateMenuDto;
import com.celerix.blog.core.domain.entity.Menu;
import com.celerix.blog.core.domain.vo.RoutersVo;

import java.util.List;
import java.util.Set;


/**
 * 菜单权限表(Menu)表服务接口
 *
 * @author celerix
 * @since 2025-11-27 22:01:06
 */
public interface MenuService extends IService<Menu> {
    Set<String> selectPermsByUserId(Long id);
    Set<Menu> selectRouterMenuTreeByUserId(Long userId);
    /**
     * 查询菜单列表 (用于菜单管理页面的列表展示)
     * @param menuName 菜单名称（模糊查询）
     * @param status 状态
     * @return 菜单列表
     */
    Set<Menu> selectMenuList(String menuName, String status);

    /**
     * 删除菜单
     * @param menuId 菜单ID
     * @return 是否成功
     */
    boolean deleteMenu(Long menuId);

    /**
     * 获取菜单下拉树列表 (用于新增/修改时的父级菜单选择)
     * @return 树形结构
     */
    Set<Menu> selectTreeSelect();

    boolean save(AddMenuDto addMenuDto);

    boolean updateById(UpdateMenuDto menu);
}

