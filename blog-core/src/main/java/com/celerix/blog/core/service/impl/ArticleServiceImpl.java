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
import com.celerix.blog.core.domain.vo.PageVo;
import com.celerix.blog.core.mapper.ArticleMapper;
import com.celerix.blog.core.mapper.CategoryMapper;
import com.celerix.blog.core.service.ArticleService;
import com.celerix.blog.core.service.CategoryService;
import com.celerix.blog.core.utils.RedisCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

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
        // 1. 查询文章信息
        Article article = getById(id);

        // 2. 查询文章分类
        Category category = categoryMapper.selectById(article.getCategoryId());

        // 3. 查询浏览量 （从redis中取出浏览量）
        Integer viewCount = redisCache.getCacheMapValue(SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY, id.toString());
        if (viewCount != null) {
            article.setViewCount(viewCount.longValue());
        }

        // 3.2 浏览量 +1 (异步更新 Redis)
        redisCache.incrementCacheMapCount(SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY, id.toString(), 1);

        // 4. 转换 VO
        ArticleDetailVo articleDetailVo = articleConverter.toDetailVo(article);
        articleDetailVo.setCategoryName(category.getName());


        return articleDetailVo;
    }
}
