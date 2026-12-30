package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.convert.CommentConverter;
import com.celerix.blog.core.domain.dto.AddCommentDto;
import com.celerix.blog.core.domain.entity.Comment;
import com.celerix.blog.core.domain.entity.CommentLike;
import com.celerix.blog.core.domain.entity.User;
import com.celerix.blog.core.domain.vo.CommentVo;
import com.celerix.blog.core.domain.vo.PageVo;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.exception.SystemException;
import com.celerix.blog.core.mapper.CommentLikeMapper;
import com.celerix.blog.core.mapper.CommentMapper;
import com.celerix.blog.core.service.CommentService;
import com.celerix.blog.core.service.UserService;
import com.celerix.blog.core.utils.IpLocationUtils;
import com.celerix.blog.core.utils.IpUtils;
import com.celerix.blog.core.utils.RedisCache;
import com.celerix.blog.core.utils.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 评论表(Comment)表服务实现类
 *
 * @author celerix
 * @since 2025-12-03 22:10:55
 */
@Service("commentService")
@RequiredArgsConstructor
@Slf4j
public class CommentServiceImpl extends ServiceImpl<CommentMapper, Comment> implements CommentService {

    private final CommentConverter commentConverter;
    private final UserService userService;
    private final HttpServletRequest request;
    private final IpLocationUtils ipLocationUtils;
    private final RedisCache redisCache;
    private final CommentLikeMapper commentLikeMapper;

    /**
     * 分页查询根评论列表
     */
    @Override
    public PageVo getRootCommentList(String commentType, Long articleId, Integer pageNum, Integer pageSize) {
        // 根据文章ID查询根评论
        LambdaQueryWrapper<Comment> queryWrapper = new LambdaQueryWrapper<>();
        // 评论类型：区分文章评论还是友链评论
        queryWrapper.eq(Objects.equals(commentType, SystemConstants.LINK_COMMENT), Comment::getType, SystemConstants.LINK_COMMENT);
        // 根据文章ID查询根评论
        queryWrapper.eq(Objects.equals(commentType, SystemConstants.ARTICLE_COMMENT), Comment::getArticleId, articleId);
        // 查询正常发布的评论
        queryWrapper.eq(Comment::getStatus, SystemConstants.COMMENT_STATUS_NORMAL);
        // 查询根评论
        queryWrapper.eq(Comment::getRootId, SystemConstants.COMMENT_IS_ROOT);
        // 按时间排序
        queryWrapper.orderByDesc(Comment::getCreateTime);

        // 分页查询
        Page<Comment> page = new Page<>(pageNum, pageSize);
        page(page, queryWrapper);
        List<Comment> rootComments = page.getRecords();
        Long pageTotal = page.getTotal();

        // 补全用户信息：昵称、头像
        List<CommentVo> rootCommentsVo = toCommentVoList(rootComments);

        return new PageVo(rootCommentsVo, pageTotal);
    }

    /**
     * 分页查询子评论列表
     */
    @Override
    public PageVo getChildrenCommentList(Long rootId, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Comment> queryWrapper = new LambdaQueryWrapper<>();
        // 查询正常发布的评论
        queryWrapper.eq(Comment::getStatus, SystemConstants.COMMENT_STATUS_NORMAL);
        // 查询评论
        queryWrapper.eq(Comment::getRootId, rootId);
        // 按时间排序
        queryWrapper.orderByDesc(Comment::getCreateTime);

        // 分页查询
        Page<Comment> page = new Page<>(pageNum, pageSize);
        page(page, queryWrapper);
        List<Comment> comments = page.getRecords();
        Long pageTotal = page.getTotal();

        // 补全用户信息：昵称、头像
        List<CommentVo> commentsVo = toCommentVoList(comments);

        return new PageVo(commentsVo, pageTotal);
    }

    /**
     * 补全用户信息
     */
    private List<CommentVo> fillUserInfo(List<CommentVo> list) {

        if (list.isEmpty()) return list;

        // 1. 统计所有需要查询的用户ID
        Set<Long> userIds = new HashSet<>();
        list.forEach(vo -> {
            userIds.add(vo.getCreateBy());
            if (vo.getToCommentUserId() != null && vo.getToCommentUserId() != -1)
                userIds.add(vo.getToCommentUserId());
        });

        // 2. 批量查询用户
        Map<Long, User> userMap = userService.listByIds(userIds)
                .stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        // 3. 批量补全用户信息
        list.forEach(vo -> {

            /* 评论者信息 */
            User createUser = userMap.get(vo.getCreateBy());
            if (createUser != null) {
                vo.setUsername(createUser.getNickName());
                vo.setAvatar(createUser.getAvatar());
            }

            /* 被回复者信息 */
            if (vo.getToCommentUserId() != null && vo.getToCommentUserId() != -1) {
                User toUser = userMap.get(vo.getToCommentUserId());
                if (toUser != null) {
                    vo.setToCommentUserName(toUser.getNickName());
                }
            }

            /* 子评论数量 */
            if (vo.getRootId() == -1) {
                // 正确：rootId = 评论 id
                Long childrenCount = count(new LambdaQueryWrapper<Comment>()
                        .eq(Comment::getRootId, vo.getId())
                        .eq(Comment::getStatus, SystemConstants.COMMENT_STATUS_NORMAL));
                vo.setChildrenCount(childrenCount);
            }
        });

        return list;
    }

    @Override
    public boolean addComment(AddCommentDto addCommentDto) {
        if (!StringUtils.hasText(addCommentDto.getContent())) {
            throw new SystemException(AppHttpCodeEnum.CONTENT_NOT_NULL);
        }

        // ================= 【安全审计增强：基于 Redis 的原子防刷机制 (10秒冷却)】 =================
        String limitKey;
        try {
            // 正常情况下，必须登录才能评论
            Long userId = SecurityUtils.getUserId();
            limitKey = "comment:limit:user:" + userId;
        } catch (Exception e) {
            // 兜底机制：防止恶意脚本绕过 Security 校验，或者未来开启了匿名评论功能时，使用 IP 防刷
            String ip = IpUtils.getIpAddr(request);
            limitKey = "comment:limit:ip:" + ip;
        }

        // 🌟 核心并发修复：使用原子的 setIfAbsent 替换掉之前的 hasKey 检查
        // 尝试在 Redis 中占位，如果 key 已存在则立刻返回 false；如果不存在则设置成功并附带 10s 过期时间。
        // 这是一步到位的原子操作，完美解决极端并发下的 TOCTOU 竞态漏洞。
        boolean canComment = redisCache.setCacheObjectIfAbsent(limitKey, "1", 10, TimeUnit.SECONDS);
        if (!canComment) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "发言过于频繁，请等待 10 秒后再试哦 🤫");
        }
        // ====================================================================================

        // 2. 转换 Entity
        Comment comment = commentConverter.toComment(addCommentDto);

        // ----------------- 【核心逻辑与水平越权安全修复开始】 -----------------
        if (addCommentDto.getToCommentId() != -1) {
            // 1. 查询被回复的目标评论
            Comment toComment = getById(addCommentDto.getToCommentId());
            if (toComment == null) {
                // 注：即使抛出异常导致评论未保存，Redis里的10秒限制依然存在（相当于惩罚恶意请求10秒），这是合理的。
                throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "回复的评论不存在或已被删除");
            }

            // 🌟 【高危漏洞修复】：彻底无视前端传入的 toCommentUserId
            // 强制从数据库中读取被回复评论的真实作者ID，防止参数篡改越权伪造
            comment.setToCommentUserId(toComment.getCreateBy());

            // 2. 判断目标评论的层级，自动计算 rootId (防止前端传错导致评论断层)
            if (toComment.getRootId() == -1) {
                // 情况 A：回复的是一级根评论 -> 当前评论属于该根评论下的子评论
                comment.setRootId(toComment.getId());
            } else {
                // 情况 B：回复的是二级子评论 (楼中楼) -> 追溯到最顶层的根评论ID
                comment.setRootId(toComment.getRootId());
            }
        } else {
            // 没有回复对象，就是一级根评论
            comment.setRootId(-1L);
            // 既然是根评论，就不存在被回复人
            comment.setToCommentUserId(-1L);
        }
        // ----------------- 【核心逻辑与水平越权安全修复结束】 -----------------

        // 3. 填充其他字段
        String ip = IpUtils.getIpAddr(request);
        comment.setIp(ip);
        comment.setAddress(ipLocationUtils.getSimpleLocation(ip));
        comment.setLikeCount(0L);
        comment.setStatus(SystemConstants.COMMENT_STATUS_NORMAL);

        // 4. 持久化到数据库
        // 注：删除了原先底部的 if(isSaved) { redisCache.setCacheObject(...) }
        // 因为限流 Key 已经在方法最顶部的 setCacheObjectIfAbsent 中成功写入了，无需重复写入。
        return save(comment);
    }

    // RedisTemplate 会将字符串消息序列化为 JSON，数字 ID 则直接以十进制存储。
    private static final DefaultRedisScript<Long> TOGGLE_LIKE = new DefaultRedisScript<>("""
            redis.call('HSETNX', KEYS[2], ARGV[1], ARGV[2])
            redis.call('SADD', KEYS[1], '-1')
            local liked = redis.call('SISMEMBER', KEYS[1], ARGV[1])
            if liked == 1 then
                redis.call('SREM', KEYS[1], ARGV[1])
                if tonumber(redis.call('HGET', KEYS[2], ARGV[1])) > 0 then
                    redis.call('HINCRBY', KEYS[2], ARGV[1], -1)
                end
                redis.call('RPUSH', KEYS[3], ARGV[3])
            else
                redis.call('SADD', KEYS[1], ARGV[1])
                redis.call('HINCRBY', KEYS[2], ARGV[1], 1)
                redis.call('RPUSH', KEYS[3], ARGV[4])
            end
            redis.call('EXPIRE', KEYS[1], 86400)
            return 1
            """, Long.class);

    @Override
    public boolean likeComment(Long commentId) {
        Long userId = SecurityUtils.getUserId();
        Comment comment = getById(commentId);
        if (comment == null || !SystemConstants.COMMENT_STATUS_NORMAL.equals(comment.getStatus())) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "评论不存在或未通过审核");
        }
        String userLikeKey = SystemConstants.REDIS_COMMENT_USER_LIKE_KEY + userId;
        if (!redisCache.hasKey(userLikeKey)) {
            loadUserLikeDataToRedis(userId);
        }
        String prefix = userId + ":" + commentId + ":";
        redisCache.redisTemplate.execute(TOGGLE_LIKE, List.of(userLikeKey,
                        SystemConstants.REDIS_COMMENT_LIKE_COUNT_KEY, SystemConstants.REDIS_LIKE_ASYNC_QUEUE),
                commentId, comment.getLikeCount() == null ? 0L : comment.getLikeCount(), prefix + "0", prefix + "1");
        return true;
    }

    /**
     * 工具方法：Entity List -> VO List 并回填用户信息
     */
    private List<CommentVo> toCommentVoList(List<Comment> list) {
        if (list == null || list.isEmpty()) {
            return new ArrayList<>();
        }

        List<CommentVo> commentVos = fillUserInfo(commentConverter.toCommentVoList(list));

        // ----------------- 【点赞信息回填】 -----------------
        List<String> commentIds = commentVos.stream()
                .map(vo -> vo.getId().toString())
                .collect(Collectors.toList());

        Long loginUserId = null;
        try {
            loginUserId = SecurityUtils.getUserId();
        } catch (Exception e) {
            // 未登录，不做处理
        }

        String userLikeKey = loginUserId == null ? null : SystemConstants.REDIS_COMMENT_USER_LIKE_KEY + loginUserId;
        if (userLikeKey != null) {
            if (!redisCache.hasKey(userLikeKey)) {
                loadUserLikeDataToRedis(loginUserId);
            }
            redisCache.expire(userLikeKey, 24, TimeUnit.HOURS);
        }

        List<Number> likeCounts = redisCache.getMultiCacheMapValue(SystemConstants.REDIS_COMMENT_LIKE_COUNT_KEY, commentIds);
        for (int i = 0; i < commentVos.size(); i++) {
            CommentVo vo = commentVos.get(i);
            Number count = likeCounts.get(i);
            if (count != null) {
                vo.setLikeCount(count.longValue());
            } else if (vo.getLikeCount() == null) {
                vo.setLikeCount(0L);
            }
            vo.setIsLiked(userLikeKey != null && redisCache.isMember(userLikeKey, vo.getId()));
        }

        return commentVos;
    }

    private static final DefaultRedisScript<Long> LOAD_LIKES = new DefaultRedisScript<>("""
            if redis.call('EXISTS', KEYS[1]) == 0 then
                for i = 1, #ARGV do redis.call('SADD', KEYS[1], ARGV[i]) end
                redis.call('EXPIRE', KEYS[1], 86400)
            end
            return 1
            """, Long.class);

    /**
     * 从数据库加载用户点赞数据到 Redis (懒加载)
     */
    private void loadUserLikeDataToRedis(Long userId) {
        LambdaQueryWrapper<CommentLike> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(CommentLike::getUserId, userId);
        List<CommentLike> likes = commentLikeMapper.selectList(queryWrapper);

        String userLikeKey = SystemConstants.REDIS_COMMENT_USER_LIKE_KEY + userId;

        // 保留哨兵，取消最后一次点赞后也不会重读尚未同步的旧关系。
        List<Long> ids = new ArrayList<>();
        ids.add(-1L);
        likes.forEach(like -> ids.add(like.getCommentId()));
        redisCache.redisTemplate.execute(LOAD_LIKES, List.of(userLikeKey), ids.toArray());
    }
}