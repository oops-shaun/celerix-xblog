package com.celerix.blog.core.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.celerix.blog.core.domain.entity.RoleMenu;
import com.celerix.blog.core.domain.vo.RoleMenuTreeVo;


/**
 * 角色和菜单关联表(RoleMenu)表服务接口
 *
 * @author celerix
 * @since 2026-01-13 15:20:44
 */
public interface RoleMenuService extends IService<RoleMenu> {
    RoleMenuTreeVo roleMenuTreeSelect(Long id);
}

