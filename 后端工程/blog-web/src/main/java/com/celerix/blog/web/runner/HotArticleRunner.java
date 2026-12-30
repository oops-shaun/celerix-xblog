package com.celerix.blog.web.runner;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.convert.ArticleConverter;
import com.celerix.blog.core.domain.entity.Article;
import com.celerix.blog.core.domain.vo.HotArticleVo;
import com.celerix.blog.core.mapper.ArticleMapper;
import com.celerix.blog.core.utils.RedisCache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
@Slf4j
@RequiredArgsConstructor
public class HotArticleRunner implements CommandLineRunner {

    private final ArticleMapper articleMapper;
    private final RedisCache redisCache;
    private final ArticleConverter articleConverter;

    @Override
    public void run(String... args) throws Exception {
        log.info("开始预热热点文章数据...");

        // 1. 查询数据库 (逻辑与 Service 中保持一致)
        // 规则：正式发布、浏览量降序、取前5条
        LambdaQueryWrapper<Article> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL);
        queryWrapper.orderByDesc(Article::getViewCount);

        Page<Article> page = new Page<>(1, 5);
        articleMapper.selectPage(page, queryWrapper);
        List<Article> articles = page.getRecords();

        if (articles.isEmpty()) {
            log.info("暂无文章数据，跳过热点文章预热");
            return;
        }

        // 2. 转换 VO
        // 注意：预热阶段可以直接使用数据库的 view_count，
        // 因为 ViewCountRunner 也会在启动时把数据库的值同步进 Redis，两者在启动瞬间是一致的。
        List<HotArticleVo> hotArticleVos = articleConverter.toHotArticleVoList(articles);

        // 3. 写入 Redis 缓存
        // 保持与 Service 一致的 Key 和过期时间 (10分钟)
        // 【修复】先删除，再存储
        String key = SystemConstants.REDIS_HOT_ARTICLE_LIST_KEY;
        redisCache.deleteObject(key); // 防止重启后追加重复数据
        redisCache.setCacheList(key, hotArticleVos);
        redisCache.expire(key, 10 * 60);

        log.info("热点文章预热完成，缓存 {} 条数据", hotArticleVos.size());
    }
}