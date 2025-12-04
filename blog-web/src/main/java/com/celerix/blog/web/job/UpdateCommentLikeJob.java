package com.celerix.blog.web.job;

import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.entity.Comment;
import com.celerix.blog.core.service.CommentService;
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
public class UpdateCommentLikeJob {

    private final RedisCache redisCache;
    private final CommentService commentService;

    // 每 20 分钟同步一次点赞数
    @Scheduled(cron = "0 0/20 * * * ?")
    public void updateCommentLikeCount() {
        // 1. 获取 Redis 中所有点赞数
        Map<String, Integer> commentLikeMap = redisCache.getCacheMap(SystemConstants.REDIS_COMMENT_LIKE_COUNT_KEY);

        if (commentLikeMap == null || commentLikeMap.isEmpty()) {
            return;
        }

        // 2. 转换为实体列表
        List<Comment> comments = commentLikeMap.entrySet().stream()
                .map(entry -> {
                    Comment comment = new Comment();
                    comment.setId(Long.valueOf(entry.getKey()));
                    comment.setLikeCount(entry.getValue().longValue());
                    return comment;
                })
                .collect(Collectors.toList());

        // 3. 批量更新数据库
        commentService.updateBatchById(comments);
        log.info("定时任务：同步评论点赞数成功，共更新 {} 条", comments.size());
    }
}
