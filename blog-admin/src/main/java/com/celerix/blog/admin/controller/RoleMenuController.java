package com.celerix.blog.admin.controller;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.service.RoleMenuService;
import io.swagger.annotations.Api;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequiredArgsConstructor
@RequestMapping("/system/role")
@Api(tags = "角色菜单管理")
public class RoleMenuController {

    private final RoleMenuService roleMenuService;

    @GetMapping("/roleMenuTreeSelect/{id}")
    public ResponseResult<?> roleMenuTreeSelect(@PathVariable Long id) {
        return ResponseResult.okResult(roleMenuService.roleMenuTreeSelect(id));
    }
}
