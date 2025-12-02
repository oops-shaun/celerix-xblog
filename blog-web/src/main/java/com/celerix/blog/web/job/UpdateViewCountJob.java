package com.celerix.blog.web.job;

import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.entity.Article;
import com.celerix.blog.core.service.ArticleService;
import com.celerix.blog.core.utils.RedisCache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@Slf4j
@RequiredArgsConstructor
public class UpdateViewCountJob {

    private final RedisCache redisCache;
    private final ArticleService articleService;

    /**
     * 每隔 10 分钟执行一次同步
     * Cron表达式: 秒 分 时 日 月 周
     */
    @Scheduled(cron = "0 0/10 * * * ?")
    public void updateViewCount() {
        // 1. 获取 Redis 中的浏览量数据
        Map<String, Integer> viewCountMap = redisCache.getCacheMap(SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY);

        // 2. 转换为 Entity 列表
        List<Article> articles = viewCountMap.entrySet().stream()
                .map(entry -> {
                    Article article = new Article();
                    article.setId(Long.valueOf(entry.getKey()));
                    article.setViewCount(entry.getValue().longValue());
                    return article;
                })
                .collect(Collectors.toList());

        // 3. 批量更新到数据库
        // 注意：ArticleService 需要有 updateBatchById 方法 (MyBatis Plus IService 自带)
        if (!articles.isEmpty()) {
            articleService.updateBatchById(articles);
            log.info("定时任务：已同步 {} 篇文章的浏览量到数据库", articles.size());
        }
    }
}
