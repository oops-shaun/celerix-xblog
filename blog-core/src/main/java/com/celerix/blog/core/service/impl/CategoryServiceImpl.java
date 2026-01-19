package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.convert.CategoryConverter;
import com.celerix.blog.core.domain.dto.AddCategoryDto;
import com.celerix.blog.core.domain.dto.UpdateCategoryDto;
import com.celerix.blog.core.domain.entity.Category;
import com.celerix.blog.core.domain.vo.CategoryDetailVo;
import com.celerix.blog.core.domain.vo.CategoryVo;
import com.celerix.blog.core.domain.vo.PageVo;
import com.celerix.blog.core.mapper.CategoryMapper;
import com.celerix.blog.core.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Set;

/**
 * 文章分类表(Category)表服务实现类
 *
 * @author celerix
 * @since 2025-11-30 16:24:51
 */
@Service("categoryService")
@RequiredArgsConstructor
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    private final CategoryConverter categoryConverter;



    @Override
    public List<CategoryDetailVo> getCategoryList() {
        // 查询正式发布文章的分类ID
        LambdaQueryWrapper<Category> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Category::getStatus, SystemConstants.STATUS_NORMAL);
        queryWrapper.eq(Category::getDelFlag, SystemConstants.NOT_DELETED);

        List<Category> categories = list(queryWrapper);
        List<CategoryDetailVo> categoryDetailVoList = categoryConverter.toCategoryDetailVoList(categories);
        return categoryDetailVoList;
    }

    // 后台模块
    @Override
    public PageVo list(Integer pageNum, Integer pageSize, String name, String status) {
        // 查询正式发布文章的分类ID
        LambdaQueryWrapper<Category> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .like(StringUtils.hasText(name),Category::getName, name)
                .like(StringUtils.hasText(status),Category::getStatus, status);

        // 执行分页查询
        Page<Category> page = new Page<>(pageNum, pageSize);
        page(page, queryWrapper);
        List<Category> categories = page.getRecords();
        long total = page.getTotal();

        List<CategoryDetailVo> categoryDetailVoList = categoryConverter.toCategoryDetailVoList(categories);
        PageVo pageVo = new PageVo(categoryDetailVoList, total);
        return pageVo;
    }

    // 前台模块：分页查询分类列表
    @Override
    public PageVo getCategoryList(Integer pageNum, Integer pageSize) {
        // 查询正式发布文章的分类ID
        LambdaQueryWrapper<Category> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Category::getStatus, SystemConstants.STATUS_NORMAL);
        queryWrapper.eq(Category::getDelFlag, SystemConstants.NOT_DELETED);

        // 执行分页查询
        Page<Category> page = new Page<>(pageNum, pageSize);
        page(page, queryWrapper);
        List<Category> categories = page.getRecords();
        long total = page.getTotal();

        List<CategoryDetailVo> categoryDetailVoList = categoryConverter.toCategoryDetailVoList(categories);
        PageVo pageVo = new PageVo(categoryDetailVoList, total);
        return pageVo;
    }

    // 根据分类Id查询分类详情
    @Override
    public CategoryDetailVo detail(Long id) {
        Category category = getById(id);
        CategoryDetailVo categoryDetailVo = categoryConverter.toCategoryDetailVo(category);
        return categoryDetailVo;
    }

    // 文章列表查询分类名使用：根据分类id查询分类名
    @Override
    public CategoryVo getCategoryVo(Long id) {
        Category category = getById(id);
        CategoryVo categoryVo = categoryConverter.toCategoryVo(category);
        return categoryVo;
    }

    // 分类页面：查询所有分类名
    @Override
    public List<CategoryVo> getAllCategories() {
        // TODO：之后可优化为树形结构查询
        LambdaQueryWrapper<Category> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Category::getDelFlag, SystemConstants.NOT_DELETED);
        queryWrapper.eq(Category::getStatus, SystemConstants.STATUS_NORMAL);

        List<Category> categoryList = list(queryWrapper);
        List<CategoryVo> categoryVoList = categoryConverter.toCategoryVoList(categoryList);
        return categoryVoList;

    }

    @Override
    public boolean updateCategory(UpdateCategoryDto categoryDto) {
        Category category = categoryConverter.toCategory(categoryDto);
        return updateById(category);
    }

    @Override
    public boolean addCategory(AddCategoryDto addCategoryDto) {
        Category category = categoryConverter.toCategory(addCategoryDto);
        return save(category);
    }

    @Override
    public boolean deleteCategory(Set<Integer> categoryId) {
        return removeByIds(categoryId);
    }


}
