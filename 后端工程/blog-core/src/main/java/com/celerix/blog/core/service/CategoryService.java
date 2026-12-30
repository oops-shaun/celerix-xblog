package com.celerix.blog.core.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.AddCategoryDto;
import com.celerix.blog.core.domain.dto.UpdateCategoryDto;
import com.celerix.blog.core.domain.entity.Category;
import com.celerix.blog.core.domain.vo.CategoryDetailVo;
import com.celerix.blog.core.domain.vo.CategoryVo;
import com.celerix.blog.core.domain.vo.PageVo;

import java.util.List;
import java.util.Set;


/**
 * 文章分类表(Category)表服务接口
 *
 * @author celerix
 * @since 2025-11-30 16:24:51
 */
public interface CategoryService extends IService<Category> {

    PageVo list(Integer pageNum, Integer pageSize, String name, String status);

    List<CategoryDetailVo> getCategoryList();

    PageVo getCategoryList(Integer pageNum, Integer pageSize);

    CategoryDetailVo detail(Long id);

    CategoryVo getCategoryVo(Long id);

    List<CategoryVo> getAllCategories();

    boolean updateCategory(UpdateCategoryDto categoryDto);

    boolean addCategory(AddCategoryDto addCategoryDto);

    boolean deleteCategory(Set<Integer> categoryId);
}

