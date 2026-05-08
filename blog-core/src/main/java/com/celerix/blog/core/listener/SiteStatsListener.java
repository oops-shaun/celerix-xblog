package com.celerix.blog.core.listener;

import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.event.SiteStatsChangeEvent;
import com.celerix.blog.core.utils.RedisCache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class SiteStatsListener {

    private final RedisCache redisCache;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStatsChange(SiteStatsChangeEvent event) {
        try {
            redisCache.incrementCacheMapCount(SystemConstants.REDIS_SITE_STATS_KEY, event.getStatType(), event.getDelta());
            log.info("全站统计缓存更新成功，类型: {}, 变更值: {}", event.getStatType(), event.getDelta());
        } catch (Exception e) {
            log.error("更新全站统计缓存失败", e);
        }
    }
}
