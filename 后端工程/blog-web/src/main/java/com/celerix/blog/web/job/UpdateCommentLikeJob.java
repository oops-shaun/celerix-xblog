package com.celerix.blog.web.job;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.entity.CommentLike;
import com.celerix.blog.core.mapper.CommentLikeMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import com.celerix.blog.core.utils.RedisCache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
@Slf4j
@RequiredArgsConstructor
public class UpdateCommentLikeJob {

    private final RedisCache redisCache;
    private final JdbcTemplate jdbcTemplate;
    private final CommentLikeMapper commentLikeMapper;

    // 每 20 分钟同步一次点赞数
    @Scheduled(cron = "0 0/20 * * * ?")
    public void updateCommentLikeCount() {
        Map<String, Number> counts = redisCache.getCacheMap(SystemConstants.REDIS_COMMENT_LIKE_COUNT_KEY);
        if (counts == null || counts.isEmpty()) {
            return;
        }
        List<Object[]> rows = counts.entrySet().stream()
                .map(e -> new Object[]{e.getValue().longValue(), Long.valueOf(e.getKey()), e.getValue().longValue()})
                .toList();
        // 计数同步不属于内容编辑，不触发实体的审计字段自动填充。
        jdbcTemplate.batchUpdate("UPDATE blog_comment SET like_count = ? WHERE id = ? AND del_flag = 0 "
                + "AND NOT (like_count <=> ?)", rows);
    }

    /**
     * 新增：每 1 分钟同步一次点赞关系 (消费 Redis 队列)
     */
    @Scheduled(cron = "0 0/1 * * * ?")
    public void syncLikeRelation() {
        String key = SystemConstants.REDIS_LIKE_ASYNC_QUEUE;
        int batchSize = 1000;

        for (int i = 0; i < batchSize; i++) {
            // 生产端 RPUSH，按 FIFO 处理。单个定时消费者在写库成功后才确认。
            Object head = redisCache.redisTemplate.opsForList().index(key, 0);
            if (head == null) {
                return;
            }
            Long userId;
            Long commentId;
            String[] parts = head.toString().split(":", -1);
            try {
                if (parts.length != 3 || !("1".equals(parts[2]) || "0".equals(parts[2]))) {
                    throw new IllegalArgumentException("点赞消息格式错误");
                }
                userId = Long.valueOf(parts[0]);
                commentId = Long.valueOf(parts[1]);
            } catch (IllegalArgumentException malformed) {
                log.warn("跳过无效点赞消息: {}", head);
                redisCache.redisTemplate.opsForList().leftPop(key);
                continue;
            }
            try {
                if ("1".equals(parts[2])) {
                    try {
                        commentLikeMapper.insert(CommentLike.builder().userId(userId).commentId(commentId).build());
                    } catch (DuplicateKeyException duplicate) {
                        // 已落库但未确认的消息，由 (comment_id, user_id) 唯一索引保证幂等。
                    }
                } else {
                    commentLikeMapper.delete(new LambdaQueryWrapper<CommentLike>()
                            .eq(CommentLike::getUserId, userId)
                            .eq(CommentLike::getCommentId, commentId));
                }
            } catch (Exception e) {
                log.error("同步点赞关系失败，保留消息等待重试", e);
                return;
            }
            redisCache.redisTemplate.opsForList().leftPop(key);
        }
    }
}
