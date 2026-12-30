package com.celerix.blog.web.controller;

import com.celerix.blog.core.annotation.SystemLog;
import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/category")
@RequiredArgsConstructor
public class CategoryController {

    public final CategoryService categoryService;

    @GetMapping("/categoryList")
    @SystemLog(businessName = "分页查询分类列表")
    public ResponseResult<?> getCategoryList(@RequestParam("pageNum") Integer pageNum, @RequestParam("pageSize")Integer pageSize) {
        return ResponseResult.okResult(categoryService.getCategoryList(pageNum,pageSize));
    }

    @GetMapping("/allCategoryNames")
    @SystemLog(businessName = "查询所有分类名")
    public ResponseResult<?> getAllCategories() {
        return ResponseResult.okResult(categoryService.getAllCategories());
    }
}
