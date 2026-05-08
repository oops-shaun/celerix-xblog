package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.convert.CategoryConverter;
import com.celerix.blog.core.domain.dto.AddCategoryDto;
import com.celerix.blog.core.domain.dto.UpdateCategoryDto;
import com.celerix.blog.core.domain.entity.Article;
import com.celerix.blog.core.domain.entity.Category;
import com.celerix.blog.core.domain.vo.CategoryDetailVo;
import com.celerix.blog.core.domain.vo.CategoryVo;
import com.celerix.blog.core.domain.vo.PageVo;
import com.celerix.blog.core.mapper.ArticleMapper;
import com.celerix.blog.core.mapper.CategoryMapper;
import com.celerix.blog.core.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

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
    private final ArticleMapper articleMapper; // 注入文章的Service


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

        // 1. 查询所有正常状态的分类
        LambdaQueryWrapper<Category> categoryWrapper = new LambdaQueryWrapper<>();
        categoryWrapper.eq(Category::getDelFlag, SystemConstants.NOT_DELETED);
        categoryWrapper.eq(Category::getStatus, SystemConstants.STATUS_NORMAL);
        List<Category> categoryList = list(categoryWrapper);

        if (categoryList == null || categoryList.isEmpty()) {
            return Collections.emptyList();
        }

        // 2. 提取所有分类的 ID
        List<Long> categoryIds = categoryList.stream()
                .map(Category::getId)
                .collect(Collectors.toList());

        // 3. 查询这些分类下的正常文章数量 (使用 QueryWrapper 进行分组统计)
        // 对应的 SQL 大致为: SELECT category_id, count(*) as count FROM article WHERE ... GROUP BY category_id
        QueryWrapper<Article> articleQueryWrapper = new QueryWrapper<>();
        articleQueryWrapper.select("category_id", "count(id) as count")
                .eq("del_flag", SystemConstants.NOT_DELETED)
                .eq("status", SystemConstants.STATUS_NORMAL) // 确保只统计已发布的正常文章
                .in("category_id", categoryIds)
                .groupBy("category_id");

        // listMaps 会返回形如 [{category_id=1, count=10}, {category_id=2, count=5}] 的结果
        List<Map<String, Object>> countMapList = articleMapper.selectMaps(articleQueryWrapper);

        // 4. 将统计结果转换为 Map<分类ID, 文章数量>，方便后续快速匹配
        Map<Long, Long> categoryCountMap = countMapList.stream()
                .collect(Collectors.toMap(
                        map -> ((Number) map.get("category_id")).longValue(),
                        map -> ((Number) map.get("count")).longValue()
                ));

        // 5. 将 Category 转换为 CategoryVo，并赋值文章数量
        List<CategoryVo> categoryVoList = categoryConverter.toCategoryVoList(categoryList);
        for (CategoryVo vo : categoryVoList) {
            // 如果 Map 中没有该分类的统计数据，说明文章数为 0
            vo.setArticleCount(categoryCountMap.getOrDefault(vo.getId(), 0L));
        }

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
