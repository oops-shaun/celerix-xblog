package com.celerix.blog.web.job;

import com.celerix.blog.core.constants.SystemConstants;
import org.springframework.jdbc.core.JdbcTemplate;
import com.celerix.blog.core.utils.RedisCache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
@RequiredArgsConstructor
public class UpdateViewCountJob {

    private final RedisCache redisCache;
    private final JdbcTemplate jdbcTemplate;

    /**
     * 每隔 10 分钟执行一次同步
     */
    @Scheduled(cron = "0 0/10 * * * ?")
    public void updateViewCount() {
        Map<String, Number> counts = redisCache.getCacheMap(SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY);
        if (counts == null || counts.isEmpty()) {
            return;
        }
        List<Object[]> rows = counts.entrySet().stream()
                .map(e -> new Object[]{e.getValue().longValue(), Long.valueOf(e.getKey()), e.getValue().longValue()})
                .toList();
        // 计数同步不属于内容编辑，不触发实体的审计字段自动填充。
        int[] updated = jdbcTemplate.batchUpdate("UPDATE blog_article SET view_count = ? WHERE id = ? AND del_flag = 0 "
                + "AND COALESCE(view_count, 0) < ?", rows);
        if (Arrays.stream(updated).anyMatch(n -> n != 0)) {
            redisCache.deleteObject(SystemConstants.REDIS_HOT_ARTICLE_LIST_KEY);
        }
    }
}
