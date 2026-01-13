package com.celerix.blog.admin.controller;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.AddMenuDto;
import com.celerix.blog.core.domain.dto.UpdateMenuDto;
import com.celerix.blog.core.domain.entity.Menu;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.exception.SystemException;
import com.celerix.blog.core.service.MenuService;
import com.celerix.blog.core.valid.MenuAddGroup;
import com.celerix.blog.core.valid.MenuUpdateGroup;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/system/menu")
@RequiredArgsConstructor
public class MenuController {
    private final MenuService menuService;

    /**
     * 1. 获取菜单列表
     * 前端通常会把这个扁平列表转换成树形表格展示
     */
    @GetMapping("/list")
    public ResponseResult<?> list(String status, String menuName) {
        Set<Menu> menus = menuService.selectMenuList(menuName, status);
        return ResponseResult.okResult(menus);
    }

    /**
     * 2. 新增菜单
     */
    @PostMapping
    public ResponseResult<?> add(@Validated(MenuAddGroup.class) @RequestBody AddMenuDto addMenuDto) {
        boolean flag = menuService.save(addMenuDto);
        return flag? ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    /**
     * 3. 根据ID获取菜单详情 (用于修改时的回显)
     */
    @GetMapping(value = "/{menuId}")
    public ResponseResult<?> getInfo(@PathVariable Long menuId) {
        return ResponseResult.okResult(menuService.getById(menuId));
    }

    /**
     * 4. 修改菜单
     */
    @PutMapping
    public ResponseResult<?> edit( @Validated(MenuUpdateGroup.class) UpdateMenuDto menu) {
        if (menu.getId().equals(menu.getParentId())) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "修改菜单'" + menu.getMenuName() + "'失败，上级菜单不能选择自己");
        }
        return menuService.updateById(menu)?ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    /**
     * 5. 删除菜单
     */
    @DeleteMapping("/{menuId}")
    public ResponseResult<?> delete(@PathVariable("menuId") Long menuId) {
        return menuService.deleteMenu(menuId)? ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    /**
     * 6. 获取菜单下拉树列表
     * 前端在新增/修改菜单时，点击"上级菜单"输入框，需要弹出这个树
     */
    @GetMapping("/treeSelect")
    public ResponseResult<?> treeSelect() {
        Set<Menu> menus = menuService.selectTreeSelect();
        return ResponseResult.okResult(menus);
    }
}
