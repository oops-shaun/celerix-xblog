package com.celerix.blog.core.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.celerix.blog.core.domain.entity.Menu;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;


/**
 * 菜单权限表(Menu)表数据库访问层
 *
 * @author celerix
 * @since 2025-11-27 22:01:06
 */
public interface MenuMapper extends BaseMapper<Menu> {
    Set<String> selectPermsByUserId(@Param("userId") Long userId);

    Set<Menu> selectAllRouterMenu();

    Set<Menu> selectRouterMenuByUserId(Long userId);

    List<Menu> selectAllMenus();
}
