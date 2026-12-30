package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.event.ArticleSyncEvent;
import com.celerix.blog.core.utils.WordCountUtil;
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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * 文章表(Article)表服务实现类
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
        LambdaQueryWrapper<ArticleTag> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ArticleTag::getTagId, tagId);

        List<ArticleTag> articleTags = articleTagService.list(queryWrapper);

        if (CollectionUtils.isEmpty(articleTags)) {
            return new PageVo(Collections.emptyList(), 0L);
        }

        List<Long> articleIds = articleTags.stream()
                .map(ArticleTag::getArticleId)
                .distinct()
                .collect(Collectors.toList());

        Page<Article> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Article> articleQuery = new LambdaQueryWrapper<>();
        articleQuery.eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL);
        articleQuery.eq(Article::getDelFlag, SystemConstants.NOT_DELETED);
        articleQuery.in(Article::getId, articleIds);
        articleQuery.orderByDesc(Article::getIsTop);
        articleQuery.orderByDesc(Article::getCreateTime);

        page(page, articleQuery);

        List<Article> articles = page.getRecords();
        if (CollectionUtils.isEmpty(articles)) {
            return new PageVo(Collections.emptyList(), page.getTotal());
        }

        List<Long> pageArticleIds = articles.stream().map(Article::getId).collect(Collectors.toList());
        Set<Long> categoryIds = articles.stream().map(Article::getCategoryId).collect(Collectors.toSet());

        fillViewCountFromRedis(articles, pageArticleIds);
        Map<Long, String> categoryMap = getCategoryNameMap(categoryIds);
        Map<Long, List<TagVo>> articleTagMap = tagService.getTagsMapByArticleIds(pageArticleIds);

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
        queryWrapper.orderByDesc(Article::getIsTop);
        queryWrapper.orderByDesc(Article::getCreateTime);

        Page<Article> articlePage = new Page<>(pageNum, pageSize);
        page(articlePage,queryWrapper);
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
     * 提取公共的私有方法：保存文章与标签的关联关系
     */
    private void saveArticleTags(Long articleId, List<Long> tags) {
        if (tags != null && !tags.isEmpty()) {
            tags.forEach(tagId -> {
                articleTagMapper.insert(new ArticleTag(articleId, tagId));
            });
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class) // 增加事务，保证文章与标签同时成功或失败
    public boolean add(AddArticleDto addArticleDto) {
        Article article = articleConverter.toArticle(addArticleDto);
        boolean result = save(article);
        if (result) {
            // 🌟 核心修复：写入标签关联数据
            saveArticleTags(article.getId(), addArticleDto.getTags());

            redisCache.setCacheMapValue(
                    SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY,
                    article.getId().toString(),
                    0
            );

            // 🌟 多重联动缓存作废
            redisCache.deleteObject(SystemConstants.REDIS_SITE_STATS_KEY);
            redisCache.deleteObject(SystemConstants.REDIS_HOT_ARTICLE_LIST_KEY);
            redisCache.deleteObject(SystemConstants.REDIS_CATEGORY_LIST_KEY);

            eventPublisher.publishEvent(new ArticleSyncEvent(this, Collections.singletonList(article.getId()), false));
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class) // 增加事务
    public boolean update(AddArticleDto addArticleDto) {
        Article article = articleConverter.toArticle(addArticleDto);

        // 从草稿发布：更新发布时间为当前时间
        Article existing = getById(article.getId());
        if (existing != null
                && String.valueOf(SystemConstants.ARTICLE_STATUS_DRAFT).equals(existing.getStatus())
                && String.valueOf(SystemConstants.ARTICLE_STATUS_NORMAL).equals(article.getStatus())) {
            article.setCreateTime(new Date());
        }

        if(updateById(article)){
            // 🌟 核心修复：先清理旧的标签关联，再写入新关联
            LambdaQueryWrapper<ArticleTag> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(ArticleTag::getArticleId, article.getId());
            articleTagMapper.delete(queryWrapper);

            saveArticleTags(article.getId(), addArticleDto.getTags());

            // 🌟 多重联动缓存作废
            redisCache.deleteObject(SystemConstants.REDIS_SITE_STATS_KEY);
            redisCache.deleteObject(SystemConstants.REDIS_HOT_ARTICLE_LIST_KEY);
            redisCache.deleteObject(SystemConstants.REDIS_CATEGORY_LIST_KEY);

            eventPublisher.publishEvent(new ArticleSyncEvent(this, Collections.singletonList(article.getId()), false));
            return true;
        }
        return false;
    }

    @Override
    @Transactional(rollbackFor = Exception.class) // 强事务保证
    public boolean delete(Set<Integer> articleIds) {
        if (CollectionUtils.isEmpty(articleIds)) return false;

        // 🌟【铁律三执行：从子到父】1. 优先物理清理多对多中间表 (blog_article_tag)
        LambdaQueryWrapper<ArticleTag> tagWrapper = new LambdaQueryWrapper<>();
        tagWrapper.in(ArticleTag::getArticleId, articleIds);
        articleTagMapper.delete(tagWrapper);

        // 🌟【核心修复基于 schema】2. 级联逻辑删除文章关联的所有评论 (blog_comment)
        // 使用实体类触发 MyBatis-Plus 的逻辑删除 (更新 del_flag = 1)
        Comment deleteComment = new Comment();
        deleteComment.setDelFlag(1);
        LambdaUpdateWrapper<Comment> commentWrapper = new LambdaUpdateWrapper<>();
        commentWrapper.in(Comment::getArticleId, articleIds);
        // 这里不要用物理 delete，评论数据具有留存价值，跟随文章一起逻辑删除即可
        commentMapper.update(deleteComment, commentWrapper);

        // 3. 最后逻辑删除文章主表本身
        boolean result = removeByIds(articleIds);

        if (result) {
            // 多重联动缓存作废
            redisCache.deleteObject(SystemConstants.REDIS_SITE_STATS_KEY);
            redisCache.deleteObject(SystemConstants.REDIS_HOT_ARTICLE_LIST_KEY);
            redisCache.deleteObject(SystemConstants.REDIS_CATEGORY_LIST_KEY);

            List<Long> longIds = articleIds.stream()
                    .map(Long::valueOf)
                    .collect(Collectors.toList());

            // 同步删除 ES 索引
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
        // 恢复你原本最简洁的写法，不使用 SQL 的 CHAR_LENGTH
        LambdaQueryWrapper<Article> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL)
                .orderByDesc(Article::getIsTop)
                .orderByDesc(Article::getCreateTime);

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

            // 🌟 【核心修改】：从内存中的 article 实体拿到 content，实时计算出纯字数，并赋给 VO
            int pureWordCount = WordCountUtil.computeWordCount(article.getContent());
            vo.setWordCount(pureWordCount);

            return vo;
        }).collect(Collectors.toList());

        return new PageVo(articleListVos, articlePage.getTotal());
    }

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

    private Map<Long, String> getCategoryNameMap(Set<Long> categoryIds) {
        if (CollectionUtils.isEmpty(categoryIds)) return Collections.emptyMap();
        return categoryService.listByIds(categoryIds).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName, (v1, v2) -> v1));
    }

    @Override
    public void syncAllArticleToEs() {
        LambdaQueryWrapper<Article> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL);
        List<Article> articles = list(queryWrapper);

        if (CollectionUtils.isEmpty(articles)) {
            return;
        }

        List<Long> articleIds = articles.stream()
                .map(Article::getId)
                .collect(Collectors.toList());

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

    @Override
    public ArticleDetailVo getArticleDetail(Long id, Long tagId, Long categoryId) {
        Article article = getById(id);

        if (article == null || String.valueOf(SystemConstants.ARTICLE_STATUS_DRAFT).equals(article.getStatus())) {
            throw new RuntimeException("文章不存在或未发布");
        }

        CompletableFuture<CategoryVo> categoryFuture = CompletableFuture.supplyAsync(() ->
                categoryService.getCategoryVo(article.getCategoryId())
        );

        CompletableFuture<List<TagVo>> tagsFuture = CompletableFuture.supplyAsync(() -> {
            List<Long> articleIds = Collections.singletonList(id);
            return tagService.getTagsMapByArticleIds(articleIds).getOrDefault(id, Collections.emptyList());
        });

        CompletableFuture<Long> commentCountFuture = CompletableFuture.supplyAsync(() -> {
            LambdaQueryWrapper<Comment> commentWrapper = new LambdaQueryWrapper<>();
            commentWrapper.eq(Comment::getArticleId, id)
                    .eq(Comment::getType, "0");
            return commentMapper.selectCount(commentWrapper);
        });

        // 构建文章ID有序列表，用于确定上一篇/下一篇
        // 若传入 tagId/categoryId，则在对应范围内查找，否则使用全局列表
        List<Long> orderedIds;
        if (tagId != null) {
            orderedIds = articleTagMapper.selectList(
                    new LambdaQueryWrapper<ArticleTag>()
                            .eq(ArticleTag::getTagId, tagId)
                            .select(ArticleTag::getArticleId)
            ).stream().map(ArticleTag::getArticleId).collect(Collectors.toList());
            if (!orderedIds.isEmpty()) {
                LambdaQueryWrapper<Article> sortWrapper = new LambdaQueryWrapper<>();
                sortWrapper.select(Article::getId)
                        .in(Article::getId, orderedIds)
                        .eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL)
                        .eq(Article::getDelFlag, SystemConstants.NOT_DELETED)
                        .orderByDesc(Article::getIsTop)
                        .orderByDesc(Article::getCreateTime)
                        .orderByDesc(Article::getId);
                orderedIds = list(sortWrapper).stream().map(Article::getId).collect(Collectors.toList());
            }
        } else if (categoryId != null) {
            LambdaQueryWrapper<Article> orderWrapper = new LambdaQueryWrapper<>();
            orderWrapper.select(Article::getId)
                    .eq(Article::getCategoryId, categoryId)
                    .eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL)
                    .eq(Article::getDelFlag, SystemConstants.NOT_DELETED)
                    .orderByDesc(Article::getIsTop)
                    .orderByDesc(Article::getCreateTime)
                    .orderByDesc(Article::getId);
            orderedIds = list(orderWrapper).stream().map(Article::getId).collect(Collectors.toList());
        } else {
            LambdaQueryWrapper<Article> orderWrapper = new LambdaQueryWrapper<>();
            orderWrapper.select(Article::getId)
                    .eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL)
                    .eq(Article::getDelFlag, SystemConstants.NOT_DELETED)
                    .orderByDesc(Article::getIsTop)
                    .orderByDesc(Article::getCreateTime)
                    .orderByDesc(Article::getId);
            orderedIds = list(orderWrapper).stream().map(Article::getId).collect(Collectors.toList());
        }

        Long prevId = null;
        Long nextId = null;
        for (int i = 0; i < orderedIds.size(); i++) {
            if (orderedIds.get(i).equals(id)) {
                if (i > 0) prevId = orderedIds.get(i - 1);
                if (i < orderedIds.size() - 1) nextId = orderedIds.get(i + 1);
                break;
            }
        }

        CompletableFuture<Void> viewCountFuture = CompletableFuture.runAsync(() -> {
            redisCache.incrementCacheMapCount(SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY, id.toString(), 1);
            redisCache.deleteObject(SystemConstants.REDIS_HOT_ARTICLE_LIST_KEY);
        }).exceptionally(e -> {
            log.error("Redis 增加文章浏览量异常，articleId: {}", id);
            return null;
        });

        CompletableFuture.allOf(categoryFuture, tagsFuture, commentCountFuture, viewCountFuture).join();

        ArticleDetailVo articleDetailVo = articleConverter.toDetailVo(article);

        CategoryVo category = categoryFuture.join();
        articleDetailVo.setCategoryName(category != null ? category.getName() : null);
        articleDetailVo.setTags(tagsFuture.join());
        articleDetailVo.setCommentCount(commentCountFuture.join());

        if (prevId != null) {
            Article prev = getById(prevId);
            if (prev != null) {
                articleDetailVo.setPrevArticle(convertToNavArticleVo(prev));
            }
        }

        if (nextId != null) {
            Article next = getById(nextId);
            if (next != null) {
                articleDetailVo.setNextArticle(convertToNavArticleVo(next));
            }
        }

        Integer viewCount = redisCache.getCacheMapValue(SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY, id.toString());
        if (viewCount != null) {
            articleDetailVo.setViewCount(viewCount.longValue());
        }

        return articleDetailVo;
    }

    @Override
    public ArticleDetailVo getArticleDetailForAdmin(Long id) {
        Article article = getById(id);

        if (article == null) {
            throw new RuntimeException("文章不存在");
        }

        CompletableFuture<CategoryVo> categoryFuture = CompletableFuture.supplyAsync(() ->
                categoryService.getCategoryVo(article.getCategoryId())
        );

        CompletableFuture<List<TagVo>> tagsFuture = CompletableFuture.supplyAsync(() -> {
            List<Long> articleIds = Collections.singletonList(id);
            return tagService.getTagsMapByArticleIds(articleIds).getOrDefault(id, Collections.emptyList());
        });

        CompletableFuture.allOf(categoryFuture, tagsFuture).join();

        ArticleDetailVo articleDetailVo = articleConverter.toDetailVo(article);

        CategoryVo category = categoryFuture.join();
        articleDetailVo.setCategoryName(category != null ? category.getName() : null);
        articleDetailVo.setTags(tagsFuture.join());

        Integer viewCount = redisCache.getCacheMapValue(SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY, id.toString());
        if (viewCount != null) {
            articleDetailVo.setViewCount(viewCount.longValue());
        }

        return articleDetailVo;
    }

    private NavArticleVo convertToNavArticleVo(Article article) {
        NavArticleVo vo = new NavArticleVo();
        vo.setId(article.getId());
        vo.setTitle(article.getTitle());
        vo.setThumbnail(article.getThumbnail());
        vo.setSummary(article.getSummary());
        return vo;
    }
}