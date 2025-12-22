package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.convert.ArticleConverter;
import com.celerix.blog.core.domain.entity.Article;
import com.celerix.blog.core.domain.entity.Category;
import com.celerix.blog.core.domain.vo.ArticleDetailVo;
import com.celerix.blog.core.domain.vo.ArticleListVo;
import com.celerix.blog.core.domain.vo.HotArticleVo;
import com.celerix.blog.core.domain.vo.PageVo;
import com.celerix.blog.core.mapper.ArticleMapper;
import com.celerix.blog.core.mapper.CategoryMapper;
import com.celerix.blog.core.service.ArticleService;
import com.celerix.blog.core.utils.RedisCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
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
    private final CategoryMapper categoryMapper;
    private final RedisCache redisCache;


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
        // ----------------- 【核心修改开始】 -----------------
        // 4. 从 Redis 获取最新浏览量并回填
        // 4.1 提取当前页所有文章的 ID 集合
        List<Object> articleIds = articles.stream()
                .map(article -> article.getId().toString())
                .collect(Collectors.toList());

        if (!articleIds.isEmpty()) {
            // 4.2 批量从 Redis 获取浏览量 (性能优化：一次网络请求搞定所有 ID)
            // 结果 list 的顺序与入参 articleIds 的顺序是一致的
            List<Integer> viewCounts = redisCache.getMultiCacheMapValue(SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY, articleIds);

            // 4.3 遍历回填
            for (int i = 0; i < articles.size(); i++) {
                Integer redisCount = viewCounts.get(i);
                // Redis 中有数据才覆盖，防止 Redis 数据丢失显示 null
                if (redisCount != null) {
                    articles.get(i).setViewCount(redisCount.longValue());
                }
            }
        }
        // ----------------- 【核心修改结束】 -----------------

        long total = articlePage.getTotal();
        // 5. 封装并返回
        // 不能直接只用 converter，因为需要查询分类名称
        List<ArticleListVo> articleListVos = articles.stream()
                .map(article -> {
                    // 1. 先进行基础属性转换 (Article -> Vo)
                    ArticleListVo vo = articleConverter.toListVo(article);

                    // 2. 根据 categoryId 查询分类名称
                    // 注意：这里需要判空，防止 article.getCategoryId() 为空
                    if (article.getCategoryId() != null) {
                        Category category = categoryMapper.selectById(article.getCategoryId());
                        if (category != null) {
                            vo.setCategoryName(category.getName());
                        }
                    }
                    return vo;
                })
                .collect(Collectors.toList());

        return new PageVo(articleListVos, total);
    }

    @Override
    public ArticleDetailVo getArticleDetail(Long id) {
        // 1 查询文章信息
        Article article = getById(id);

        // 2 查询文章分类
        Category category = categoryMapper.selectById(article.getCategoryId());

        // 3 浏览量 +1 (异步更新 Redis)
        redisCache.incrementCacheMapCount(SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY, id.toString(), 1);

        // 4 查询浏览量 （从redis中取出浏览量）
        Integer viewCount = redisCache.getCacheMapValue(SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY, id.toString());
        if (viewCount != null) {
            article.setViewCount(viewCount.longValue());
        }

        // 4 转换 VO
        ArticleDetailVo articleDetailVo = articleConverter.toDetailVo(article);
        articleDetailVo.setCategoryName(category.getName());

        return articleDetailVo;
    }


}
