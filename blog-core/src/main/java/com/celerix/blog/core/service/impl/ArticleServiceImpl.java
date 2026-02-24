package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.convert.ArticleConverter;
import com.celerix.blog.core.domain.dto.AddArticleDto;
import com.celerix.blog.core.domain.entity.Article;
import com.celerix.blog.core.domain.entity.ArticleTag;
import com.celerix.blog.core.domain.entity.Category;
import com.celerix.blog.core.domain.vo.*;
import com.celerix.blog.core.mapper.ArticleMapper;
import com.celerix.blog.core.mapper.ArticleTagMapper;
import com.celerix.blog.core.service.ArticleService;
import com.celerix.blog.core.service.ArticleTagService;
import com.celerix.blog.core.service.CategoryService;
import com.celerix.blog.core.service.TagService;
import com.celerix.blog.core.utils.RedisCache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 文章表(Article)表服务实现类
 *
 * @author celerix
 * @since 2025-11-21 22:15:29
 */
@Slf4j
@Service("articleService")
@RequiredArgsConstructor
public class ArticleServiceImpl extends ServiceImpl<ArticleMapper, Article> implements ArticleService {

    private final ArticleConverter articleConverter;
    private final CategoryService categoryService;
    private final TagService tagService;
    private final ArticleTagService articleTagService;
    private final RedisCache redisCache;
    private final ArticleTagMapper articleTagMapper;

    @Override
    public PageVo articleListByTagId(Long tagId, Integer pageNum, Integer pageSize) {
        // 1. 判断该标签下是否有文章
        LambdaQueryWrapper<ArticleTag> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ArticleTag::getTagId, tagId);

        List<ArticleTag> articleTags = articleTagService.list(queryWrapper);

        if (CollectionUtils.isEmpty(articleTags)) {
            return new PageVo(Collections.emptyList(), 0L);
        }

        // 2. 提取文章ID列表
        List<Long> articleIds = articleTags.stream()
                .map(ArticleTag::getArticleId)
                .distinct()
                .collect(Collectors.toList());

        // 3. 分页查询文章
        Page<Article> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Article> articleQuery = new LambdaQueryWrapper<>();
        articleQuery.eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL);
        articleQuery.eq(Article::getDelFlag, SystemConstants.NOT_DELETED);
        articleQuery.in(Article::getId, articleIds);
        articleQuery.orderByDesc(Article::getCreateTime);

        page(page, articleQuery);

        List<Article> articles = page.getRecords();
        if (CollectionUtils.isEmpty(articles)) {
            return new PageVo(Collections.emptyList(), page.getTotal());
        }

        // 4. 批量数据准备
        List<Long> pageArticleIds = articles.stream().map(Article::getId).collect(Collectors.toList());
        Set<Long> categoryIds = articles.stream().map(Article::getCategoryId).collect(Collectors.toSet());

        // 4.1 回填浏览量
        fillViewCountFromRedis(articles, pageArticleIds);

        // 4.2 批量查询分类名称映射
        Map<Long, String> categoryMap = getCategoryNameMap(categoryIds);

        // 4.3 批量查询标签列表映射
        Map<Long, List<TagVo>> articleTagMap = tagService.getTagsMapByArticleIds(pageArticleIds);

        // 5. 组装 VO 列表
        List<ArticleListVo> articleListVos = articles.stream().map(article -> {
            ArticleListVo vo = articleConverter.toListVo(article);
            vo.setCategoryName(categoryMap.getOrDefault(article.getCategoryId(), null));
            vo.setTags(articleTagMap.getOrDefault(article.getId(), Collections.emptyList()));
            return vo;
        }).collect(Collectors.toList());

        return new PageVo(articleListVos, page.getTotal());
    }

    @Override
    public PageVo articleListByCategoryId(Long categoryId, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Article> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Article::getDelFlag, SystemConstants.NOT_DELETED);
        queryWrapper.eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL);
        queryWrapper.eq(Article::getCategoryId, categoryId);

        Page<Article> articlePage = new Page<>(pageNum, pageSize);
        page(articlePage, queryWrapper);

        Long total = articlePage.getTotal();
        List<Article> articleList = articlePage.getRecords();

        if (!CollectionUtils.isEmpty(articleList)) {
            List<Long> articleIds = articleList.stream().map(Article::getId).collect(Collectors.toList());
            fillViewCountFromRedis(articleList, articleIds);
        }

        List<ArticleListVo> articleListVos = articleConverter.toListVos(articleList);
        return new PageVo(articleListVos, total);
    }

    @Override
    public boolean add(AddArticleDto addArticleDto) {
        Article article = articleConverter.toArticle(addArticleDto);
        boolean result = save(article);
        if (result) {
            // 【企业级修复：双写初始化】 新增文章时立即在 Redis 中占位，避免缓存击穿
            redisCache.setCacheMapValue(
                    SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY,
                    article.getId().toString(),
                    0
            );
        }
        return result;
    }

    @Override
    public boolean update(AddArticleDto addArticleDto) {
        Article article = articleConverter.toArticle(addArticleDto);
        return updateById(article);
    }

    @Override
    public boolean delete(Set<Integer> articleIds) {
        return removeByIds(articleIds);
    }

    @Override
    public List<HotArticleVo> getHotArticleList() {
        String key = SystemConstants.REDIS_HOT_ARTICLE_LIST_KEY;
        List<HotArticleVo> hotArticleVos = redisCache.getCacheList(key);

        if (hotArticleVos == null || hotArticleVos.isEmpty()) {
            LambdaQueryWrapper<Article> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL);
            queryWrapper.orderByDesc(Article::getViewCount);

            Page<Article> page = new Page<>(1, 10);
            page(page, queryWrapper);
            List<Article> articles = page.getRecords();

            hotArticleVos = articleConverter.toHotArticleVoList(articles);

            if (!hotArticleVos.isEmpty()) {
                redisCache.deleteObject(key);
                redisCache.setCacheList(key, hotArticleVos);
                redisCache.expire(key, 10 * 60);
            }
        }

        if (hotArticleVos != null && !hotArticleVos.isEmpty()) {
            List<String> articleIds = hotArticleVos.stream()
                    .map(vo -> vo.getId().toString())
                    .collect(Collectors.toList());

            List<Integer> viewCounts = redisCache.getMultiCacheMapValue(SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY, new ArrayList<>(articleIds));

            for (int i = 0; i < hotArticleVos.size(); i++) {
                // 【企业级修复：防越界与兜底】
                Integer redisCount = (!CollectionUtils.isEmpty(viewCounts) && i < viewCounts.size()) ? viewCounts.get(i) : null;
                if (redisCount != null) {
                    hotArticleVos.get(i).setViewCount(redisCount.longValue());
                } else if (hotArticleVos.get(i).getViewCount() == null) {
                    hotArticleVos.get(i).setViewCount(0L);
                }
            }
        }

        return hotArticleVos;
    }

    @Override
    public PageVo articleList(Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Article> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL);

        Page<Article> articlePage = new Page<>(pageNum, pageSize);
        page(articlePage, queryWrapper);
        List<Article> articles = articlePage.getRecords();

        if (CollectionUtils.isEmpty(articles)) {
            return new PageVo(Collections.emptyList(), 0L);
        }

        List<Long> articleIds = articles.stream().map(Article::getId).collect(Collectors.toList());
        Set<Long> categoryIds = articles.stream().map(Article::getCategoryId).collect(Collectors.toSet());

        fillViewCountFromRedis(articles, articleIds);
        Map<Long, String> categoryMap = getCategoryNameMap(categoryIds);
        Map<Long, List<TagVo>> articleTagMap = tagService.getTagsMapByArticleIds(articleIds);

        List<ArticleListVo> articleListVos = articles.stream().map(article -> {
            ArticleListVo vo = articleConverter.toListVo(article);
            vo.setCategoryName(categoryMap.getOrDefault(article.getCategoryId(), null));
            vo.setTags(articleTagMap.getOrDefault(article.getId(), Collections.emptyList()));
            return vo;
        }).collect(Collectors.toList());

        return new PageVo(articleListVos, articlePage.getTotal());
    }

    /**
     * 辅助方法：批量从 Redis 获取并回填浏览量
     */
    private void fillViewCountFromRedis(List<Article> articles, List<Long> articleIds) {
        try {
            List<String> idStrings = articleIds.stream()
                    .map(Object::toString)
                    .collect(Collectors.toList());

            List<Integer> viewCounts = redisCache.getMultiCacheMapValue(
                    SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY,
                    idStrings
            );

            if (!CollectionUtils.isEmpty(viewCounts)) {
                for (int i = 0; i < articles.size(); i++) {
                    Integer count = viewCounts.get(i);
                    if (count != null) {
                        articles.get(i).setViewCount(count.longValue());
                    } else {
                        // 【企业级修复：降级策略】 Redis 中没取到，用数据库中的值兜底，依然为空则赋 0L
                        Long dbCount = articles.get(i).getViewCount();
                        articles.get(i).setViewCount(dbCount != null ? dbCount : 0L);
                    }
                }
            } else {
                for (Article article : articles) {
                    Long dbCount = article.getViewCount();
                    article.setViewCount(dbCount != null ? dbCount : 0L);
                }
            }
        } catch (Exception e) {
            log.error("Redis 浏览量批量回填异常, 降级使用数据库或默认值", e);
            for (Article article : articles) {
                if (article.getViewCount() == null) {
                    article.setViewCount(0L);
                }
            }
        }
    }

    /**
     * 辅助方法：批量获取分类 ID 与名称的映射
     */
    private Map<Long, String> getCategoryNameMap(Set<Long> categoryIds) {
        if (CollectionUtils.isEmpty(categoryIds)) return Collections.emptyMap();
        return categoryService.listByIds(categoryIds).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName, (v1, v2) -> v1));
    }

    @Override
    public PageVo listAll(Integer pageNum, Integer pageSize, String title, String summary) {
        LambdaQueryWrapper<Article> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .like(StringUtils.hasText(title), Article::getTitle, title)
                .like(StringUtils.hasText(summary), Article::getSummary, summary);

        Page<Article> articlePage = new Page<>(pageNum, pageSize);
        page(articlePage, queryWrapper);
        List<Article> articles = articlePage.getRecords();

        if (CollectionUtils.isEmpty(articles)) {
            return new PageVo(Collections.emptyList(), 0L);
        }

        List<Long> articleIds = articles.stream().map(Article::getId).collect(Collectors.toList());
        Set<Long> categoryIds = articles.stream().map(Article::getCategoryId).collect(Collectors.toSet());

        fillViewCountFromRedis(articles, articleIds);
        Map<Long, String> categoryMap = getCategoryNameMap(categoryIds);
        Map<Long, List<TagVo>> articleTagMap = tagService.getTagsMapByArticleIds(articleIds);

        List<ArticleListVo> articleListVos = articles.stream().map(article -> {
            ArticleListVo vo = articleConverter.toListVo(article);
            vo.setCategoryName(categoryMap.getOrDefault(article.getCategoryId(), null));
            vo.setTags(articleTagMap.getOrDefault(article.getId(), Collections.emptyList()));
            return vo;
        }).collect(Collectors.toList());

        return new PageVo(articleListVos, articlePage.getTotal());
    }

    @Override
    public ArticleDetailVo getArticleDetail(Long id) {
        // 1 查询文章信息
        Article article = getById(id);
        if (article == null) {
            throw new RuntimeException("文章不存在");
        }

        List<Article> articles = new ArrayList<>();
        articles.add(article);

        // 2 查询文章分类和标签
        CategoryVo category = categoryService.getCategoryVo(article.getCategoryId());
        List<Long> articleIds = articles.stream().map(Article::getId).collect(Collectors.toList());
        Map<Long, List<TagVo>> articleTagMap = tagService.getTagsMapByArticleIds(articleIds);

        // ------------------ 【核心修复：缓存旁路模式与兜底同步】 ------------------
        String redisKey = SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY;
        String hashKey = id.toString();

        // 3.1 探空：获取 Redis 浏览量
        Integer viewCount = redisCache.getCacheMapValue(redisKey, hashKey);

        if (viewCount == null) {
            // 3.2 兜底与预热：如果 Redis 丢失（新文章未初始化或被淘汰），从 DB 获取并写回 Redis
            viewCount = article.getViewCount() != null ? article.getViewCount().intValue() : 0;
            redisCache.setCacheMapValue(redisKey, hashKey, viewCount);
        }

        // 3.3 并发自增：执行原子 +1
        redisCache.incrementCacheMapCount(redisKey, hashKey, 1);

        // 3.4 内存同步：保证本次请求返回的数据是 +1 后的最新值
        article.setViewCount(viewCount.longValue() + 1);
        // ----------------------------------------------------------------------

        // 4 转换 VO
        ArticleDetailVo articleDetailVo = articleConverter.toDetailVo(article);
        articleDetailVo.setTags(articleTagMap.getOrDefault(article.getId(), Collections.emptyList()));
        if (category != null) {
            articleDetailVo.setCategoryName(category.getName());
        }

        return articleDetailVo;
    }
}