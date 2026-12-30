package com.celerix.blog.admin.controller;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.AddCategoryDto;
import com.celerix.blog.core.domain.dto.UpdateCategoryDto;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.service.CategoryService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequiredArgsConstructor
@RequestMapping("/content/category")
@Tag(name = "分类管理", description = "文章分类的增删改查接口")
public class CategoryController {

    private final CategoryService categoryService;

    @Operation(summary = "分页查询分类列表", description = "支持模糊查询，常用于后台管理筛选分类")
    @GetMapping("/list")
    public ResponseResult<?> categoryList(
            @Parameter(description = "页号", required = true) @RequestParam Integer pageNum,
            @Parameter(description = "每页条数", required = true) @RequestParam Integer pageSize,
            @Parameter(description = "分类名（模糊查询）") @RequestParam(required = false) String name,
            @Parameter(description = "分类状态：0正常 1禁用") @RequestParam(required = false) String status
    ) {
        return ResponseResult.okResult(categoryService.list(pageNum, pageSize, name, status));
    }

    @Operation(summary = "查询所有分类", description = "用于文章发布页面的下拉框展示")
    @GetMapping("/all")
    public ResponseResult<?> listAllCategory() {
        return ResponseResult.okResult(categoryService.getAllCategories());
    }

    @Operation(summary = "获取分类详情")
    @GetMapping("/{categoryId}")
    public ResponseResult<?> categoryDetail(
            @Parameter(description = "分类 ID", required = true)
            @PathVariable Long categoryId
    ) {
        return ResponseResult.okResult(categoryService.detail(categoryId));
    }

    @Operation(summary = "更新分类")
    @PutMapping
    public ResponseResult<?> updateCategory(
            @Validated @RequestBody UpdateCategoryDto categoryDto
    ) {
        return categoryService.updateCategory(categoryDto)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @Operation(summary = "新增分类")
    @PostMapping
    public ResponseResult<?> addCategory(
            @Validated @RequestBody AddCategoryDto addCategoryDto
    ) {
        return categoryService.addCategory(addCategoryDto)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @Operation(summary = "删除分类", description = "支持批量删除（逗号分隔多个ID）")
    @DeleteMapping("/{categoryIds}")
    public ResponseResult<?> deleteCategory(
            @Parameter(description = "分类ID集合（1,2,3）", required = true)
            @PathVariable Set<Integer> categoryIds
    ) {
        return categoryService.deleteCategory(categoryIds)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }
}
