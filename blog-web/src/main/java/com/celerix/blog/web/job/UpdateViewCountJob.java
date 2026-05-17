package com.celerix.blog.web.job;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.entity.Article;
import com.celerix.blog.core.mapper.ArticleMapper;
import com.celerix.blog.core.utils.RedisCache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@Slf4j
@RequiredArgsConstructor
public class UpdateViewCountJob {

    private final RedisCache redisCache;
    private final ArticleMapper articleMapper;

    /**
     * 每隔 10 分钟执行一次同步
     * Cron表达式: 秒 分 时 日 月 周
     */
    @Scheduled(cron = "0 0/10 * * * ?")
    public void updateViewCount() {
        Map<String, Integer> viewCountMap = redisCache.getCacheMap(SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY);

        if (viewCountMap == null || viewCountMap.isEmpty()) {
            return;
        }

        int count = 0;
        for (Map.Entry<String, Integer> entry : viewCountMap.entrySet()) {
            articleMapper.update(null,
                    new LambdaUpdateWrapper<Article>()
                            .eq(Article::getId, Long.valueOf(entry.getKey()))
                            .set(Article::getViewCount, entry.getValue().longValue()));
            count++;
        }

        log.info("定时任务：已同步 {} 篇文章的浏览量到数据库", count);
    }
}
