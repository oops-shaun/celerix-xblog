package com.celerix.blog.web.runner;

import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.entity.Article;
import com.celerix.blog.core.mapper.ArticleMapper;
import com.celerix.blog.core.utils.RedisCache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@Slf4j
@RequiredArgsConstructor
public class ViewCountRunner implements CommandLineRunner {

    private final ArticleMapper articleMapper;
    private final RedisCache redisCache;

    @Override
    public void run(String... args) throws Exception {
        // 1. 查询所有文章信息 (id, viewCount)
        List<Article> articles = articleMapper.selectList(null);

        // 2. 转换为 Map<String, Integer> 结构
        // Key: articleId, Value: viewCount
        // 注意：Redis 的 Hash 结构要求 Key 为 String
        Map<String, Integer> viewCountMap = articles.stream()
                .collect(Collectors.toMap(
                        article -> article.getId().toString(),
                        article -> article.getViewCount().intValue()
                ));

        // 3. 存入 Redis
        redisCache.setCacheMap(SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY, viewCountMap);

        log.info("Redis文章浏览量预热完成，共加载 {} 条数据", viewCountMap.size());
    }
}
