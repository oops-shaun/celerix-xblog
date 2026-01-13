package com.celerix.blog.admin.controller;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.AddCategoryDto;
import com.celerix.blog.core.domain.dto.UpdateCategoryDto;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequiredArgsConstructor
@RequestMapping("/content/category")
//@Api(tags = "分类管理")
public class CategoryController {
    
    private final CategoryService categoryService;

    @GetMapping("/list")
//    @ApiOperation(value = "分页查询分类列表（模糊查询）") // 接口配置
//    @ApiImplicitParams({
//            @ApiImplicitParam(name = "pageNum", value = "页号"),
//            @ApiImplicitParam(name = "pageSize", value = "每页条数"),
//            @ApiImplicitParam(name = "name", value = "分类名"),
//            @ApiImplicitParam(name = "status", value = "状态")
//    }
//    )
    public ResponseResult<?> categoryList(Integer pageNum, Integer pageSize) {
        return ResponseResult.okResult(categoryService.getCategoryList(pageNum, pageSize));
    }
    @GetMapping("/all")
    public ResponseResult<?> listAllCategory() {
        return ResponseResult.okResult(categoryService.getAllCategories());
    }


    @GetMapping("/{categoryId}")
    public ResponseResult<?> categoryDetail(@PathVariable Long categoryId) {
        return ResponseResult.okResult(categoryService.detail(categoryId));
    }

    @PutMapping
    public ResponseResult<?> updateCategory(@Validated @RequestBody UpdateCategoryDto categoryDto) {
        return categoryService.updateCategory(categoryDto) ? ResponseResult.okResult() : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @PostMapping
    public ResponseResult<?> addCategory(@Validated @RequestBody AddCategoryDto addCategoryDto) {
        return categoryService.addCategory(addCategoryDto)?ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @DeleteMapping("/{categoryId}")
    public ResponseResult<?> deleteCategory(@PathVariable Set<Integer> categoryId) {
        return categoryService.deleteCategory(categoryId)?ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

}
