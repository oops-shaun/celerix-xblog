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

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/system/menu")
@RequiredArgsConstructor
@Tag(name = "菜单管理", description = "系统菜单的增删改查、权限树选择等接口")
public class MenuController {

    private final MenuService menuService;

    @Operation(
            summary = "获取菜单列表",
            description = "获取扁平结构的菜单列表，支持按名称及状态进行筛选"
    )
    @GetMapping("/list")
    public ResponseResult<?> list(
            @Parameter(description = "菜单状态 (0正常 1停用)") @RequestParam(required = false) String status,
            @Parameter(description = "菜单名称（模糊查询）") @RequestParam(required = false) String menuName
    ) {
        Set<Menu> menus = menuService.selectMenuList(menuName, status);
        return ResponseResult.okResult(menus);
    }

    @Operation(summary = "新增菜单", description = "添加一个新菜单，需要校验字段合法性")
    @PostMapping
    public ResponseResult<?> add(
            @Validated(MenuAddGroup.class)
            @RequestBody AddMenuDto addMenuDto
    ) {
        boolean flag = menuService.save(addMenuDto);
        return flag ? ResponseResult.okResult() : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @Operation(
            summary = "根据ID获取菜单详情",
            description = "用于修改菜单时回显菜单基本信息"
    )
    @GetMapping("/{menuId}")
    public ResponseResult<?> getInfo(
            @Parameter(description = "菜单ID", required = true)
            @PathVariable Long menuId
    ) {
        return ResponseResult.okResult(menuService.getById(menuId));
    }

    @Operation(summary = "修改菜单", description = "更新菜单信息，父级菜单不可为自身")
    @PutMapping
    public ResponseResult<?> edit(
            @RequestBody @Validated(MenuUpdateGroup.class) UpdateMenuDto menu
    ) {
        if (menu.getId().equals(menu.getParentId())) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "上级菜单不能选择自己");
        }
        return menuService.updateById(menu)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @Operation(summary = "删除菜单", description = "删除指定菜单，如果存在子菜单需校验")
    @DeleteMapping("/{menuId}")
    public ResponseResult<?> delete(
            @Parameter(description = "菜单ID", required = true)
            @PathVariable Long menuId
    ) {
        return menuService.deleteMenu(menuId)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @Operation(
            summary = "获取菜单下拉树",
            description = "用于新增和修改菜单时选择上级菜单"
    )
    @GetMapping("/treeSelect")
    public ResponseResult<?> treeSelect() {
        return ResponseResult.okResult(menuService.selectTreeSelect());
    }
}
