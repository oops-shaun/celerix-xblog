package com.celerix.blog.core.service;

import com.baomidou.mybatisplus.extension.service.IService;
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
}

