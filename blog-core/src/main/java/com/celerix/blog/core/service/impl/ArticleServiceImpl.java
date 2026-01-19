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
import com.celerix.blog.core.mapper.TagMapper;
import com.celerix.blog.core.service.ArticleService;
import com.celerix.blog.core.service.ArticleTagService;
import com.celerix.blog.core.service.CategoryService;
import com.celerix.blog.core.service.TagService;
import com.celerix.blog.core.utils.RedisCache;
import lombok.RequiredArgsConstructor;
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

        // 3. 分页查询文章（数据库负责分页，不在内存分页）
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

        // 6. 返回分页结构
        return new PageVo(articleListVos, page.getTotal());
    }

    @Override
    public PageVo articleListByCategoryId(Long categoryId, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Article> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Article::getDelFlag, SystemConstants.NOT_DELETED);
        queryWrapper.eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL);
        queryWrapper.eq(Article::getCategoryId, categoryId);

        Page<Article> articlePage = new Page<>(pageNum, pageSize);
        Long total = articlePage.getTotal();
        List<Article> articleList = articlePage.getRecords();
        List<ArticleListVo> articleListVos = articleConverter.toListVos(articleList);
        PageVo pageVo = new PageVo(articleListVos,total);
        return pageVo;
    }

    @Override
    public boolean add(AddArticleDto addArticleDto) {
        Article article = articleConverter.toArticle(addArticleDto);
        return save(article);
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
        // 1. 获取热点列表 (List结构只存"排名结构"和"基础信息")
        String key = SystemConstants.REDIS_HOT_ARTICLE_LIST_KEY;
        List<HotArticleVo> hotArticleVos = redisCache.getCacheList(key);

        // 2. 如果缓存为空，查询数据库并重建缓存
        if (hotArticleVos == null || hotArticleVos.isEmpty()) {
            LambdaQueryWrapper<Article> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL);
            queryWrapper.orderByDesc(Article::getViewCount);

            Page<Article> page = new Page<>(1, 10);
            page(page, queryWrapper);
            List<Article> articles = page.getRecords();

            // 转换 VO
            hotArticleVos = articleConverter.toHotArticleVoList(articles);

            // 【修复点1】写入 Redis 前先删除旧数据，防止 List 追加导致重复
            if (!hotArticleVos.isEmpty()) {
                redisCache.deleteObject(key); // 关键！先删
                redisCache.setCacheList(key, hotArticleVos); // 后写
                redisCache.expire(key, 10 * 60); // 10分钟过期
            }
        }

        // 3. 【修复点2】无论数据来自缓存还是数据库，都要进行"实时浏览量回填"
        // 这一步保证了用户看到的浏览量永远是 Redis 中最新的，而不是缓存时的旧快照
        if (hotArticleVos != null && !hotArticleVos.isEmpty()) {
            // 3.1 提取文章ID
            List<String> articleIds = hotArticleVos.stream()
                    .map(vo -> vo.getId().toString())
                    .collect(Collectors.toList());

            // 3.2 批量获取最新浏览量 (Hash: article:viewCount)
            List<Integer> viewCounts = redisCache.getMultiCacheMapValue(SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY, new ArrayList<>(articleIds));

            // 3.3 遍历回填到 VO 中 (只修改内存中的对象，不写回 List 缓存，减少 Redis 写压力)
            for (int i = 0; i < hotArticleVos.size(); i++) {
                Integer redisCount = viewCounts.get(i);
                if (redisCount != null) {
                    hotArticleVos.get(i).setViewCount(redisCount.longValue());
                }
            }
        }

        return hotArticleVos;
    }

    /**
     * 前台模块：用于分页查询文章列表
     * @param pageNum
     * @param pageSize
     * @return PageVo
     */
    @Override
    public PageVo articleList(Integer pageNum, Integer pageSize) {
        // 1. 创建查询条件
        LambdaQueryWrapper<Article> queryWrapper = new LambdaQueryWrapper<>();
        // 仅查询正式发布的文章
        queryWrapper.eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL);
        // 2. 创建分页对象
        Page<Article> articlePage = new Page<>(pageNum, pageSize);
        // 3. 执行分页查询
        page(articlePage, queryWrapper);
        List<Article> articles = articlePage.getRecords();
        // 如果本页无数据，直接返回，避免后续无效的 I/O 操作
        if (CollectionUtils.isEmpty(articles)) {
            return new PageVo(Collections.emptyList(), 0L);
        }

        // 提取 ID 集合，为批量查询做准备
        List<Long> articleIds = articles.stream().map(Article::getId).collect(Collectors.toList());
        Set<Long> categoryIds = articles.stream().map(Article::getCategoryId).collect(Collectors.toSet());

        // 【并发/并行优化点】批量获取关联数据
        // 批量回填 Redis 实时浏览量
        fillViewCountFromRedis(articles, articleIds);

        // 批量获取分类映射 (Key: CategoryId, Value: CategoryName)
        Map<Long, String> categoryMap = getCategoryNameMap(categoryIds);

        // 批量获取标签映射 (Key: ArticleId, Value: List<TagVo>)
        Map<Long, List<TagVo>> articleTagMap = tagService.getTagsMapByArticleIds(articleIds);

        // 内存聚合：将基础数据、分类信息、标签信息组装进 VO
        List<ArticleListVo> articleListVos = articles.stream().map(article -> {
            ArticleListVo vo = articleConverter.toListVo(article);

            // 设置分类名称：从内存 Map 获取，复杂度 O(1)
            vo.setCategoryName(categoryMap.getOrDefault(article.getCategoryId(), null));

            // 设置标签列表：从内存 Map 获取，复杂度 O(1)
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
            // 1. 将 Long 类型的 ID 转换为 String 列表
            List<String> idStrings = articleIds.stream()
                    .map(Object::toString)
                    .collect(Collectors.toList());

            // 2. 【核心修复点】直接传入 idStrings 集合。
            // 不要使用 Collections.singleton()，否则会导致嵌套集合引发 ClassCastException
            List<Integer> viewCounts = redisCache.getMultiCacheMapValue(
                    SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY,
                    idStrings
            );

            // 3. 遍历回填
            if (!CollectionUtils.isEmpty(viewCounts)) {
                for (int i = 0; i < articles.size(); i++) {
                    Integer count = viewCounts.get(i);
                    if (count != null) {
                        articles.get(i).setViewCount(count.longValue());
                    }
                }
            }
        } catch (Exception e) {
            log.error("Redis 浏览量回填异常", e);
        }
    }
    /**
     * 辅助方法：批量获取分类 ID 与名称的映射
     */
    private Map<Long, String> getCategoryNameMap(Set<Long> categoryIds) {
        if (CollectionUtils.isEmpty(categoryIds)) return Collections.emptyMap();

        // TODO: 在 CategoryService 中实现批量查询接口，并配合本地缓存（如 Caffeine）
        return categoryService.listByIds(categoryIds).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName, (v1, v2) -> v1));
    }

    /**
     * 后台模块：分页查询文章列表（模糊查询）
     * @param pageNum
     * @param pageSize
     * @param title
     * @param summary
     * @return PageVo
     */
    @Override
    public PageVo listAll(Integer pageNum, Integer pageSize, String title, String summary) {
        // 1. 创建查询条件
        LambdaQueryWrapper<Article> queryWrapper = new LambdaQueryWrapper<>();
        // 仅在查询关键字不为空的时候做模糊查询
        queryWrapper
                .like(StringUtils.hasText(title),Article::getTitle, title)
                .like(StringUtils.hasText(summary),Article::getSummary, summary);
        // 2. 创建分页对象
        Page<Article> articlePage = new Page<>(pageNum, pageSize);
        // 3. 执行分页查询
        page(articlePage, queryWrapper);
        List<Article> articles = articlePage.getRecords();
        // 1. 如果本页无数据，直接返回，避免后续无效的 I/O 操作
        if (CollectionUtils.isEmpty(articles)) {
            return new PageVo(Collections.emptyList(), 0L);
        }

        // 2. 提取 ID 集合，为批量查询做准备
        List<Long> articleIds = articles.stream().map(Article::getId).collect(Collectors.toList());
        Set<Long> categoryIds = articles.stream().map(Article::getCategoryId).collect(Collectors.toSet());

        // 3. 【并发/并行优化点】批量获取关联数据
        // 3.1 批量回填 Redis 实时浏览量
        fillViewCountFromRedis(articles, articleIds);

        // 3.2 批量获取分类映射 (Key: CategoryId, Value: CategoryName)
        Map<Long, String> categoryMap = getCategoryNameMap(categoryIds);

        // 3.3 批量获取标签映射 (Key: ArticleId, Value: List<TagVo>)
        Map<Long, List<TagVo>> articleTagMap = tagService.getTagsMapByArticleIds(articleIds);

        // 4. 内存聚合：将基础数据、分类信息、标签信息组装进 VO
        List<ArticleListVo> articleListVos = articles.stream().map(article -> {
            ArticleListVo vo = articleConverter.toListVo(article);

            // 设置分类名称：从内存 Map 获取，复杂度 O(1)
            vo.setCategoryName(categoryMap.getOrDefault(article.getCategoryId(), null));

            // 设置标签列表：从内存 Map 获取，复杂度 O(1)
            vo.setTags(articleTagMap.getOrDefault(article.getId(), Collections.emptyList()));

            return vo;
        }).collect(Collectors.toList());

        return new PageVo(articleListVos, articlePage.getTotal());
    }

    @Override
    public ArticleDetailVo getArticleDetail(Long id) {
        // 1 查询文章信息
        Article article = getById(id);
        List<Article> articles = new ArrayList<>();
        articles.add(article);

        // 2 查询文章分类和标签
        CategoryVo category = categoryService.getCategoryVo(article.getCategoryId());
        List<Long> articleIds = articles.stream().map(Article::getId).collect(Collectors.toList());
        Map<Long, List<TagVo>> articleTagMap = tagService.getTagsMapByArticleIds(articleIds);


        // 3 浏览量 +1 (异步更新 Redis)
        redisCache.incrementCacheMapCount(SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY, id.toString(), 1);

        // 4 查询浏览量 （从redis中取出浏览量）
        Integer viewCount = redisCache.getCacheMapValue(SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY, id.toString());
        if (viewCount != null) {
            article.setViewCount(viewCount.longValue());
        }

        // 4 转换 VO
        ArticleDetailVo articleDetailVo = articleConverter.toDetailVo(article);
        articleDetailVo.setTags(articleTagMap.getOrDefault(article.getId(), Collections.emptyList()));
        articleDetailVo.setCategoryName(category.getName());

        return articleDetailVo;
    }

}
