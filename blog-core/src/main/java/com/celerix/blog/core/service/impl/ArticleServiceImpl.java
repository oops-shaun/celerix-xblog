package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.event.ArticleSyncEvent;
import com.celerix.blog.core.event.SiteStatsChangeEvent;
import org.springframework.context.ApplicationEventPublisher;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.convert.ArticleConverter;
import com.celerix.blog.core.domain.dto.AddArticleDto;
import com.celerix.blog.core.domain.entity.Article;
import com.celerix.blog.core.domain.entity.ArticleTag;
import com.celerix.blog.core.domain.entity.Category;
import com.celerix.blog.core.domain.entity.Comment;
import com.celerix.blog.core.domain.vo.*;
import com.celerix.blog.core.mapper.ArticleMapper;
import com.celerix.blog.core.mapper.ArticleTagMapper;
import com.celerix.blog.core.mapper.CommentMapper;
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
import java.util.concurrent.CompletableFuture;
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
    private final CommentMapper commentMapper;
    private final ApplicationEventPublisher eventPublisher;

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
        queryWrapper.orderByDesc(Article::getCreateTime);

        Page<Article> articlePage = new Page<>(pageNum, pageSize);
        page(articlePage,queryWrapper);
        List<Article> articles = articlePage.getRecords();

        // 1. 如果为空直接返回
        if (CollectionUtils.isEmpty(articles)) {
            return new PageVo(Collections.emptyList(), 0L);
        }

        // 2. 提取数据准备批量查询
        List<Long> articleIds = articles.stream().map(Article::getId).collect(Collectors.toList());
        Set<Long> categoryIds = articles.stream().map(Article::getCategoryId).collect(Collectors.toSet());

        // 3. 关联数据获取 (复用你已有的辅助方法)
        fillViewCountFromRedis(articles, articleIds); // 回填实时浏览量
        Map<Long, String> categoryMap = getCategoryNameMap(categoryIds); // 分类名称
        Map<Long, List<TagVo>> articleTagMap = tagService.getTagsMapByArticleIds(articleIds); // 标签列表

        // 4. 组装 VO
        List<ArticleListVo> articleListVos = articles.stream().map(article -> {
            ArticleListVo vo = articleConverter.toListVo(article);
            vo.setCategoryName(categoryMap.getOrDefault(article.getCategoryId(), null));
            vo.setTags(articleTagMap.getOrDefault(article.getId(), Collections.emptyList()));
            return vo;
        }).collect(Collectors.toList());

        return new PageVo(articleListVos, articlePage.getTotal());
    }

    @Override
    public boolean add(AddArticleDto addArticleDto) {
        Article article = articleConverter.toArticle(addArticleDto);
        boolean result = save(article);
        if (result) {
            // 占位浏览量
            redisCache.setCacheMapValue(
                    SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY,
                    article.getId().toString(),
                    0
            );
            // 触发全站文章数 +1
            eventPublisher.publishEvent(new SiteStatsChangeEvent(this, SystemConstants.STATS_ARTICLE_COUNT, 1));

            // 【修改点】：将单个 articleId 包装为只包含一个元素的 List
            eventPublisher.publishEvent(new ArticleSyncEvent(this, Collections.singletonList(article.getId()), false));
        }
        return result;
    }

    @Override
    public boolean update(AddArticleDto addArticleDto) {
        Article article = articleConverter.toArticle(addArticleDto);
        if(updateById(article)){
            // 【修改点】：同样将单个 articleId 包装为 List
            eventPublisher.publishEvent(new ArticleSyncEvent(this, Collections.singletonList(article.getId()), false));
            return true;
        }
        return false;
    }

    @Override
    public boolean delete(Set<Integer> articleIds) {
        if (CollectionUtils.isEmpty(articleIds)) return false;

        // 1. 执行数据库逻辑
        boolean result = removeByIds(articleIds);

        if (result) {
            // 2. 统计信息变更事件
            eventPublisher.publishEvent(new SiteStatsChangeEvent(this,
                    SystemConstants.STATS_ARTICLE_COUNT, -articleIds.size()));

            // 3. 核心：触发 ES 批量同步事件
            // 将 Integer 转换为 Long 集合以匹配 ES 索引的主键类型
            List<Long> longIds = articleIds.stream()
                    .map(Long::valueOf)
                    .collect(Collectors.toList());

            eventPublisher.publishEvent(new ArticleSyncEvent(this, longIds, true));
        }
        return result;
    }

    @Override
    public List<HotArticleVo> getHotArticleList() {
        String key = SystemConstants.REDIS_HOT_ARTICLE_LIST_KEY;
        List<HotArticleVo> hotArticleVos = redisCache.getCacheList(key);

        if (hotArticleVos == null || hotArticleVos.isEmpty()) {
            LambdaQueryWrapper<Article> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL);
            queryWrapper.orderByDesc(Article::getViewCount);

            Page<Article> page = new Page<>(1, 5);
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
        // 仅查询正式发布的文章
        queryWrapper
                .eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL)
                .orderByDesc(Article::getCreateTime);
        // 2. 创建分页对象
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
    public void syncAllArticleToEs() {
        // 1. 查询出所有状态为“正常发布”的文章
        LambdaQueryWrapper<Article> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL);
        List<Article> articles = list(queryWrapper);

        if (CollectionUtils.isEmpty(articles)) {
            return;
        }

        // 2. 提取出所有文章的 ID 集合
        List<Long> articleIds = articles.stream()
                .map(Article::getId)
                .collect(Collectors.toList());

        // 3. 发布批量同步事件（交给监听器在后台线程慢慢刷入 ES）
        eventPublisher.publishEvent(new ArticleSyncEvent(this, articleIds, false));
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

    /**
     * 【企业级高并发重构】获取文章详情
     * @param id 文章ID
     * @return ArticleDetailVo
     */
    @Override
    public ArticleDetailVo getArticleDetail(Long id) {
        // 1. 查询主文章信息（这是前提，必须先拿到）
        Article article = getById(id);

        if (article == null || article.getStatus().equals(SystemConstants.ARTICLE_STATUS_DRAFT)) {
            throw new RuntimeException("文章不存在或未发布");
        }

        // ================= 企业级并行优化起步 =================
        // 利用 CompletableFuture 将互相不依赖的 I/O 操作放进线程池并行执行

        // 2.1 异步查询：分类信息
        CompletableFuture<CategoryVo> categoryFuture = CompletableFuture.supplyAsync(() ->
                categoryService.getCategoryVo(article.getCategoryId())
        );

        // 2.2 异步查询：标签信息
        CompletableFuture<List<TagVo>> tagsFuture = CompletableFuture.supplyAsync(() -> {
            List<Long> articleIds = Collections.singletonList(id);
            return tagService.getTagsMapByArticleIds(articleIds).getOrDefault(id, Collections.emptyList());
        });

        // 2.3 异步查询：评论总数 (仅统计当前文章下的文章评论 type = '0')
        CompletableFuture<Long> commentCountFuture = CompletableFuture.supplyAsync(() -> {
            LambdaQueryWrapper<Comment> commentWrapper = new LambdaQueryWrapper<>();
            commentWrapper.eq(Comment::getArticleId, id)
                    .eq(Comment::getType, "0"); // 0 代表文章评论
            return commentMapper.selectCount(commentWrapper);
        });

        // 2.4 异步查询：上一篇文章 (ID < 当前ID 的第一条)
        CompletableFuture<Article> prevArticleFuture = CompletableFuture.supplyAsync(() -> {
            LambdaQueryWrapper<Article> prevWrapper = new LambdaQueryWrapper<>();
            prevWrapper.lt(Article::getId, id)
                    .eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL)
                    .eq(Article::getDelFlag, SystemConstants.NOT_DELETED)
                    .orderByDesc(Article::getId)
                    .last("LIMIT 1"); // SQL级别限制取1条
            return getOne(prevWrapper, false);
        });

        // 2.5 异步查询：下一篇文章 (ID > 当前ID 的第一条)
        CompletableFuture<Article> nextArticleFuture = CompletableFuture.supplyAsync(() -> {
            LambdaQueryWrapper<Article> nextWrapper = new LambdaQueryWrapper<>();
            nextWrapper.gt(Article::getId, id)
                    .eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL)
                    .eq(Article::getDelFlag, SystemConstants.NOT_DELETED)
                    .orderByAsc(Article::getId)
                    .last("LIMIT 1"); // SQL级别限制取1条
            return getOne(nextWrapper, false);
        });

        // 3. 异步操作：Redis 浏览量 +1 (Fire-and-forget，不需要阻塞等待它完成)
        CompletableFuture.runAsync(() ->
                redisCache.incrementCacheMapCount(SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY, id.toString(), 1)
        ).exceptionally(e -> {
            log.error("Redis 增加文章浏览量异常，articleId: {}");
            return null;
        });

        // 4. 主线程阻塞：等待所有查询数据的并行任务全部完成
        CompletableFuture.allOf(categoryFuture, tagsFuture, commentCountFuture, prevArticleFuture, nextArticleFuture).join();
        // ================= 并行优化结束 =================

        // 5. 组装 VO (此时所有 Future 都能瞬间 get() 到结果)
        ArticleDetailVo articleDetailVo = articleConverter.toDetailVo(article);

        CategoryVo category = categoryFuture.join();
        articleDetailVo.setCategoryName(category != null ? category.getName() : null);
        articleDetailVo.setTags(tagsFuture.join());
        articleDetailVo.setCommentCount(commentCountFuture.join());

        // 5.1 组装上一篇
        Article prev = prevArticleFuture.join();
        if (prev != null) {
            articleDetailVo.setPrevArticle(convertToNavArticleVo(prev));
        }

        // 5.2 组装下一篇
        Article next = nextArticleFuture.join();
        if (next != null) {
            articleDetailVo.setNextArticle(convertToNavArticleVo(next));
        }

        // 6. 从 Redis 中获取最新的浏览量数据
        Integer viewCount = redisCache.getCacheMapValue(SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY, id.toString());
        if (viewCount != null) {
            articleDetailVo.setViewCount(viewCount.longValue());
        }

        return articleDetailVo;
    }
    /**
     * 辅助方法：将 Article 转换为上下篇导航专用的轻量级 VO
     */
    private NavArticleVo convertToNavArticleVo(Article article) {
        NavArticleVo vo = new NavArticleVo();
        vo.setId(article.getId());
        vo.setTitle(article.getTitle());
        vo.setThumbnail(article.getThumbnail());
        vo.setSummary(article.getSummary());
        return vo;
    }

}