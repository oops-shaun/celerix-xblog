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
        List<CommentVo> rootCommentsVo = commentConverter.toCommentVoList(rootComments);
        rootCommentsVo = fillUserInfo(rootCommentsVo);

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
        List<CommentVo> commentsVo = commentConverter.toCommentVoList(comments);
        commentsVo = fillUserInfo(commentsVo);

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

    @Override
    public boolean likeComment(Long commentId) {
        Long userId = SecurityUtils.getUserId();
        String userLikeKey = SystemConstants.REDIS_COMMENT_USER_LIKE_KEY + userId;

        // 1. 判断是否已点赞
        boolean isLiked = redisCache.isMember(userLikeKey, commentId);

        if (isLiked) {
            // --- 取消点赞 ---
            redisCache.incrementCacheMapCount(SystemConstants.REDIS_COMMENT_LIKE_COUNT_KEY, commentId.toString(), -1);
            redisCache.removeSetMember(userLikeKey, commentId);

            // 【异步持久化】推入队列：标识为 0 (取消点赞)
            String msg = userId + ":" + commentId + ":0";
            redisCache.setCacheList(SystemConstants.REDIS_LIKE_ASYNC_QUEUE, Collections.singletonList(msg));
        } else {
            // --- 点赞 ---
            redisCache.incrementCacheMapCount(SystemConstants.REDIS_COMMENT_LIKE_COUNT_KEY, commentId.toString(), 1);
            redisCache.addSetMember(userLikeKey, commentId);

            // 【异步持久化】推入队列：标识为 1 (点赞)
            String msg = userId + ":" + commentId + ":1";
            redisCache.setCacheList(SystemConstants.REDIS_LIKE_ASYNC_QUEUE, Collections.singletonList(msg));
        }

        // 刷新 TTL
        redisCache.expire(userLikeKey, 24, TimeUnit.HOURS);

        return true;
    }

    /**
     * 工具方法：Entity List -> VO List 并回填用户信息
     */
    private List<CommentVo> toCommentVoList(List<Comment> list) {
        if (list == null || list.isEmpty()) {
            return new ArrayList<>();
        }

        List<CommentVo> commentVos = commentConverter.toCommentVoList(list);

        // 1. 收集所有涉及的用户 ID
        Set<Long> userIds = new HashSet<>();
        for (CommentVo vo : commentVos) {
            userIds.add(vo.getCreateBy()); // 评论者ID
            if (vo.getToCommentUserId() != null && vo.getToCommentUserId() != -1) {
                userIds.add(vo.getToCommentUserId()); // 被回复者ID
            }
        }

        if (userIds.isEmpty()) {
            return commentVos;
        }

        // 2. 批量查询数据库
        List<User> users = userService.listByIds(userIds);
        if (log.isDebugEnabled()) {
            log.debug("批量查询用户数量: {}, 用户ID列表: {}", users.size(), userIds);
        }

        Map<Long, User> userMap = users.stream().collect(Collectors.toMap(User::getId, u -> u));

        // 3. 内存回填
        for (CommentVo vo : commentVos) {
            // 回填评论者信息
            User createUser = userMap.get(vo.getCreateBy());
            if (createUser != null) {
                vo.setUsername(createUser.getNickName());
                vo.setAvatar(createUser.getAvatar());
            } else {
                vo.setUsername("未知用户");
                vo.setAvatar("https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png");
            }

            // 回填被回复者信息
            if (vo.getToCommentUserId() != null && vo.getToCommentUserId() != -1) {
                User toUser = userMap.get(vo.getToCommentUserId());
                if (toUser != null) {
                    vo.setToCommentUserName(toUser.getNickName());
                } else {
                    vo.setToCommentUserName("未知用户");
                }
            }
        }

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

        List<Integer> likeCounts = redisCache.getMultiCacheMapValue(SystemConstants.REDIS_COMMENT_LIKE_COUNT_KEY, new ArrayList<>(commentIds));

        for (int i = 0; i < commentVos.size(); i++) {
            CommentVo vo = commentVos.get(i);

            // 回填点赞数
            Integer redisCount = likeCounts.get(i);
            if (redisCount != null) {
                vo.setLikeCount(redisCount.longValue());
            } else {
                if (vo.getLikeCount() == null) vo.setLikeCount(0L);
            }

            // 回填 isLiked 状态
            if (loginUserId != null) {
                String userLikeKey = SystemConstants.REDIS_COMMENT_USER_LIKE_KEY + loginUserId;

                if (!redisCache.hasKey(userLikeKey)) {
                    loadUserLikeDataToRedis(loginUserId);
                }

                boolean isLiked = redisCache.isMember(userLikeKey, vo.getId());
                vo.setIsLiked(isLiked);

                redisCache.expire(userLikeKey, 24, TimeUnit.HOURS);
            } else {
                vo.setIsLiked(false);
            }
        }

        return commentVos;
    }

    /**
     * 从数据库加载用户点赞数据到 Redis (懒加载)
     */
    private void loadUserLikeDataToRedis(Long userId) {
        LambdaQueryWrapper<CommentLike> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(CommentLike::getUserId, userId);
        List<CommentLike> likes = commentLikeMapper.selectList(queryWrapper);

        String userLikeKey = SystemConstants.REDIS_COMMENT_USER_LIKE_KEY + userId;

        if (likes.isEmpty()) {
            redisCache.addSetMember(userLikeKey, -1L);
            redisCache.expire(userLikeKey, 1, TimeUnit.HOURS);
            return;
        }

        for (CommentLike like : likes) {
            redisCache.addSetMember(userLikeKey, like.getCommentId());
        }

        redisCache.expire(userLikeKey, 24, TimeUnit.HOURS);
    }
}