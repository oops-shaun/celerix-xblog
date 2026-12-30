package com.celerix.blog.web.job;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.entity.Comment;
import com.celerix.blog.core.domain.entity.CommentLike;
import com.celerix.blog.core.mapper.CommentLikeMapper;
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
    private final CommentLikeMapper commentLikeMapper;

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

    /**
     * 新增：每 1 分钟同步一次点赞关系 (消费 Redis 队列)
     */
    @Scheduled(cron = "0 0/1 * * * ?")
    public void syncLikeRelation() {
        String key = SystemConstants.REDIS_LIKE_ASYNC_QUEUE;
        int batchSize = 1000;

        for (int i = 0; i < batchSize; i++) {
            // 弹出队列数据
            Object obj = redisCache.redisTemplate.opsForList().rightPop(key);
            if (obj == null) {
                break;
            }

            try {
                // 格式解析：userId:commentId:type
                String msg = (String) obj;
                String[] split = msg.split(":");
                if (split.length < 3) continue;

                Long userId = Long.valueOf(split[0]);
                Long commentId = Long.valueOf(split[1]);
                String type = split[2];

                if ("1".equals(type)) {
                    // --- 点赞：插入数据库 ---
                    // 【优化后】使用 Builder 构建，且无需手动设置时间
                    CommentLike like = CommentLike.builder()
                            .userId(userId)
                            .commentId(commentId)
                            .build();

                    try {
                        commentLikeMapper.insert(like); // MP 会自动填充 createTime
                    } catch (Exception e) {
                        // 忽略唯一索引冲突
                    }
                } else {
                    // --- 取消点赞：删除数据库 ---
                    LambdaQueryWrapper<CommentLike> wrapper = new LambdaQueryWrapper<>();
                    wrapper.eq(CommentLike::getUserId, userId);
                    wrapper.eq(CommentLike::getCommentId, commentId);
                    commentLikeMapper.delete(wrapper);
                }
            } catch (Exception e) {
                log.error("同步点赞关系异常, 数据: {}", obj, e);
            }
        }
        log.info("定时任务：同步点赞关系成功");
    }
}
