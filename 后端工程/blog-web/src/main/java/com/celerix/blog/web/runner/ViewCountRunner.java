package com.celerix.blog.web.runner;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.entity.Article;
import com.celerix.blog.core.mapper.ArticleMapper;
import com.celerix.blog.core.utils.RedisCache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Slf4j
@RequiredArgsConstructor
public class ViewCountRunner implements CommandLineRunner {

    private final ArticleMapper articleMapper;
    private final RedisCache redisCache;

    @Override
    public void run(String... args) throws Exception {
        // 1. 查询所有文章信息 (id, viewCount)
        List<Article> articles = articleMapper.selectList(new QueryWrapper<Article>().select("id", "view_count"));

        for (Article article : articles) {
            redisCache.redisTemplate.opsForHash().putIfAbsent(SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY,
                    article.getId().toString(), article.getViewCount() == null ? 0L : article.getViewCount());
        }
        log.info("Redis 文章浏览量预热完成，共检查 {} 条数据", articles.size());
    }
}
