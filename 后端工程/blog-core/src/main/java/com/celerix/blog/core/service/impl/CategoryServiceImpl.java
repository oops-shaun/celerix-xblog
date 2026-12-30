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
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.exception.SystemException;
import com.celerix.blog.core.mapper.ArticleMapper;
import com.celerix.blog.core.mapper.CategoryMapper;
import com.celerix.blog.core.service.CategoryService;
import com.celerix.blog.core.event.ArticleSyncEvent;
import com.celerix.blog.core.utils.RedisCache;
import org.springframework.context.ApplicationEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 文章分类表(Category)表服务实现类
 */
@Service("categoryService")
@RequiredArgsConstructor
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    private final CategoryConverter categoryConverter;
    private final ArticleMapper articleMapper;
    private final RedisCache redisCache;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public List<CategoryDetailVo> getCategoryList() {
        LambdaQueryWrapper<Category> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Category::getStatus, SystemConstants.STATUS_NORMAL);
        queryWrapper.eq(Category::getDelFlag, SystemConstants.NOT_DELETED);

        List<Category> categories = list(queryWrapper);
        return categoryConverter.toCategoryDetailVoList(categories);
    }

    @Override
    public PageVo list(Integer pageNum, Integer pageSize, String name, String status) {
        LambdaQueryWrapper<Category> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .like(StringUtils.hasText(name),Category::getName, name)
                .like(StringUtils.hasText(status),Category::getStatus, status);

        Page<Category> page = new Page<>(pageNum, pageSize);
        page(page, queryWrapper);
        List<Category> categories = page.getRecords();

        List<CategoryDetailVo> categoryDetailVoList = categoryConverter.toCategoryDetailVoList(categories);
        return new PageVo(categoryDetailVoList, page.getTotal());
    }

    @Override
    public PageVo getCategoryList(Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Category> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Category::getStatus, SystemConstants.STATUS_NORMAL);
        queryWrapper.eq(Category::getDelFlag, SystemConstants.NOT_DELETED);

        Page<Category> page = new Page<>(pageNum, pageSize);
        page(page, queryWrapper);
        List<Category> categories = page.getRecords();

        List<CategoryDetailVo> categoryDetailVoList = categoryConverter.toCategoryDetailVoList(categories);
        return new PageVo(categoryDetailVoList, page.getTotal());
    }

    @Override
    public CategoryDetailVo detail(Long id) {
        Category category = getById(id);
        return categoryConverter.toCategoryDetailVo(category);
    }

    @Override
    public CategoryVo getCategoryVo(Long id) {
        Category category = getById(id);
        return categoryConverter.toCategoryVo(category);
    }

    @Override
    public List<CategoryVo> getAllCategories() {
        // 🌟 走统一常量的缓存
        List<CategoryVo> cachedList = redisCache.getCacheList(SystemConstants.REDIS_CATEGORY_LIST_KEY);
        if (cachedList != null && !cachedList.isEmpty()) {
            return cachedList;
        }

        LambdaQueryWrapper<Category> categoryWrapper = new LambdaQueryWrapper<>();
        categoryWrapper.eq(Category::getDelFlag, SystemConstants.NOT_DELETED);
        categoryWrapper.eq(Category::getStatus, SystemConstants.STATUS_NORMAL);
        List<Category> categoryList = list(categoryWrapper);

        if (categoryList == null || categoryList.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> categoryIds = categoryList.stream()
                .map(Category::getId)
                .collect(Collectors.toList());

        QueryWrapper<Article> articleQueryWrapper = new QueryWrapper<>();
        articleQueryWrapper.select("category_id", "count(id) as count")
                .eq("del_flag", SystemConstants.NOT_DELETED)
                .eq("status", SystemConstants.STATUS_NORMAL)
                .in("category_id", categoryIds)
                .groupBy("category_id");

        List<Map<String, Object>> countMapList = articleMapper.selectMaps(articleQueryWrapper);

        Map<Long, Long> categoryCountMap = countMapList.stream()
                .collect(Collectors.toMap(
                        map -> ((Number) map.get("category_id")).longValue(),
                        map -> ((Number) map.get("count")).longValue()
                ));

        List<CategoryVo> categoryVoList = categoryConverter.toCategoryVoList(categoryList);
        for (CategoryVo vo : categoryVoList) {
            vo.setArticleCount(categoryCountMap.getOrDefault(vo.getId(), 0L));
        }

        if (!categoryVoList.isEmpty()) {
            redisCache.setCacheList(SystemConstants.REDIS_CATEGORY_LIST_KEY, categoryVoList, 24 * 60 * 60);
        }

        return categoryVoList;
    }

    @Override
    public boolean updateCategory(UpdateCategoryDto categoryDto) {
        Category category = categoryConverter.toCategory(categoryDto);
        boolean result = updateById(category);
        if (result) {
            redisCache.deleteObject(SystemConstants.REDIS_SITE_STATS_KEY);
            redisCache.deleteObject(SystemConstants.REDIS_CATEGORY_LIST_KEY);
            List<Long> ids = articleMapper.selectList(new QueryWrapper<Article>()
                    .select("id").eq("category_id", category.getId()))
                    .stream().map(Article::getId).toList();
            if (!ids.isEmpty()) {
                eventPublisher.publishEvent(new ArticleSyncEvent(this, ids, false));
            }
        }
        return result;
    }

    @Override
    public boolean addCategory(AddCategoryDto addCategoryDto) {
        Category category = categoryConverter.toCategory(addCategoryDto);
        boolean result = save(category);
        if (result) {
            // 🌟 联动作废全站统计和列表
            redisCache.deleteObject(SystemConstants.REDIS_SITE_STATS_KEY);
            redisCache.deleteObject(SystemConstants.REDIS_CATEGORY_LIST_KEY);
        }
        return result;
    }

    @Override
    public boolean deleteCategory(Set<Integer> categoryIds) {
        if (CollectionUtils.isEmpty(categoryIds)) {
            return false;
        }

        // 🌟【强校验1基于 schema】：校验是否存在子分类
        LambdaQueryWrapper<Category> childWrapper = new LambdaQueryWrapper<>();
        childWrapper.in(Category::getPid, categoryIds);
        childWrapper.eq(Category::getDelFlag, SystemConstants.NOT_DELETED);
        if (count(childWrapper) > 0) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "部分分类下包含子分类，请先删除或转移子分类后重试！");
        }

        // 【强校验2】：校验是否有关联文章
        LambdaQueryWrapper<Article> articleWrapper = new LambdaQueryWrapper<>();
        articleWrapper.in(Article::getCategoryId, categoryIds);
        articleWrapper.eq(Article::getDelFlag, SystemConstants.NOT_DELETED);
        if (articleMapper.selectCount(articleWrapper) > 0) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "部分分类下仍存在关联文章，不允许删除！");
        }

        boolean result = removeByIds(categoryIds);
        if (result) {
            redisCache.deleteObject(SystemConstants.REDIS_SITE_STATS_KEY);
            redisCache.deleteObject(SystemConstants.REDIS_CATEGORY_LIST_KEY);
        }
        return result;
    }
}