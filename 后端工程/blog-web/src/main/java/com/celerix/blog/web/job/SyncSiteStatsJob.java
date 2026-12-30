package com.celerix.blog.web.job;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.entity.Article;
import com.celerix.blog.core.domain.entity.Category;
import com.celerix.blog.core.domain.entity.Tag;
import com.celerix.blog.core.mapper.ArticleMapper;
import com.celerix.blog.core.mapper.CategoryMapper;
import com.celerix.blog.core.mapper.TagMapper;
import com.celerix.blog.core.utils.RedisCache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
@Slf4j
@RequiredArgsConstructor
public class SyncSiteStatsJob {

    private final ArticleMapper articleMapper;
    private final TagMapper tagMapper;
    private final CategoryMapper categoryMapper;
    private final RedisCache redisCache;

    /**
     * 每天凌晨 3 点执行，重置并同步真实的数据库统计数据到 Redis
     */
    @Scheduled(cron = "0 0 3 * * ?")
    public void syncSiteStats() {
        log.info("定时任务：开始同步全站统计数据到 Redis...");

        long articleCount = articleMapper.selectCount(new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL)
                .eq(Article::getDelFlag, SystemConstants.NOT_DELETED));

        long tagCount = tagMapper.selectCount(new LambdaQueryWrapper<Tag>()
                .eq(Tag::getDelFlag, SystemConstants.NOT_DELETED));

        long categoryCount = categoryMapper.selectCount(new LambdaQueryWrapper<Category>()
                .eq(Category::getStatus, SystemConstants.CATEGORY_STATUS_NORMAL)
                .eq(Category::getDelFlag, SystemConstants.NOT_DELETED));

        Map<String, String> statsMap = new HashMap<>();
        statsMap.put(SystemConstants.STATS_ARTICLE_COUNT, String.valueOf(articleCount));
        statsMap.put(SystemConstants.STATS_TAG_COUNT, String.valueOf(tagCount));
        statsMap.put(SystemConstants.STATS_CATEGORY_COUNT, String.valueOf(categoryCount));

        redisCache.setCacheMap(SystemConstants.REDIS_SITE_STATS_KEY, statsMap);
        redisCache.expire(SystemConstants.REDIS_SITE_STATS_KEY, 24 * 60 * 60);
        log.info("定时任务：全站统计数据同步完成");
    }
}
