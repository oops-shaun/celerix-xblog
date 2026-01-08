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
     * */
    @Override
    public PageVo getRootCommentList(String commentType, Long articleId, Integer pageNum, Integer pageSize) {
        // 根据文章ID查询根评论
        LambdaQueryWrapper<Comment> queryWrapper = new LambdaQueryWrapper<>();
        // 评论类型：区分文章评论还是友链评论
        queryWrapper.eq(Objects.equals(commentType,SystemConstants.LINK_COMMENT),Comment::getType,SystemConstants.LINK_COMMENT);
        // 根据文章ID查询根评论
        queryWrapper.eq(Objects.equals(commentType,SystemConstants.ARTICLE_COMMENT),Comment::getArticleId,articleId);
        // 查询正常发布的评论
        queryWrapper.eq(Comment::getStatus,SystemConstants.COMMENT_STATUS_NORMAL);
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

        PageVo pageVo = new PageVo(rootCommentsVo,pageTotal);
        return pageVo;
    }
    /**
     * 分页查询子评论列表
     * */
    @Override
    public PageVo getChildrenCommentList(Long rootId, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Comment> queryWrapper = new LambdaQueryWrapper<>();
        // 查询正常发布的评论
        queryWrapper.eq(Comment::getStatus,SystemConstants.COMMENT_STATUS_NORMAL);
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

        PageVo pageVo = new PageVo(commentsVo,pageTotal);
        return pageVo;
    }

    /**
     * 补全用户信息
     * */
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

            /** 评论者信息 */
            User createUser = userMap.get(vo.getCreateBy());
            if (createUser != null) {
                vo.setUsername(createUser.getNickName());
                vo.setAvatar(createUser.getAvatar());
            }

            /** 被回复者信息 */
            if (vo.getToCommentUserId() != null && vo.getToCommentUserId() != -1) {
                User toUser = userMap.get(vo.getToCommentUserId());
                if (toUser != null) {
                    vo.setToCommentUserName(toUser.getNickName());
                }
            }

            /** 子评论数量 */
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

//    @Override
//    public PageVo getCommentList(String commentType, Long articleId, Integer pageNum, Integer pageSize) {
//        // 1. 根据文章id查询根评论
//        LambdaQueryWrapper<Comment> queryWrapper = new LambdaQueryWrapper<>();
//        // 评论类型：如果是文章评论，必须传articleId
//        queryWrapper.eq(Objects.equals(SystemConstants.ARTICLE_COMMENT,commentType), Comment::getArticleId, articleId);
//        // 评论类型
//        queryWrapper.eq(Comment::getType, commentType);
//        // 状态必须正常
//        queryWrapper.eq(Comment::getStatus, SystemConstants.COMMENT_STATUS_NORMAL);
//        // 根评论
//        queryWrapper.eq(Comment::getRootId, SystemConstants.COMMENT_IS_ROOT);
//        // 按时间倒序（最新的在最上面）
//        queryWrapper.orderByDesc(Comment::getCreateTime);
//
//        // 封装分页返回
//        // 创建分页对象
//        // 分页查询
//        Page<Comment> commentPage = new Page<>(pageNum, pageSize);
//        // 执行分页查询
//        page(commentPage, queryWrapper);
//        List<Comment> rootComments = commentPage.getRecords();
//        if (rootComments.isEmpty()) {
//            return new PageVo(Collections.emptyList(), 0L);
//        }
//        // 2. VO转换 (使用 MapStruct)
//        List<CommentVo> commentVos = toCommentVoList(rootComments);
//
//        // 3. 批量查询子评论
//        List<Long> rootIds = rootComments.stream().map(Comment::getId).collect(Collectors.toList());
//
//        LambdaQueryWrapper<Comment> childWrapper = new LambdaQueryWrapper<>();
//        childWrapper.in(Comment::getRootId, rootIds);
//        childWrapper.eq(Comment::getStatus, SystemConstants.COMMENT_STATUS_NORMAL);
//        childWrapper.orderByAsc(Comment::getCreateTime);
//        List<Comment> childComments = list(childWrapper);
//
//        // 3.3 转换子评论 VO
//        List<CommentVo> childCommentVos = toCommentVoList(childComments);
//
//        // 3.4 内存分组
//        Map<Long, List<CommentVo>> childrenMap = childCommentVos.stream()
//                .collect(Collectors.groupingBy(CommentVo::getRootId));
//
//        // 3.5 组装
//        for (CommentVo rootVo : commentVos) {
//            rootVo.setChildren(childrenMap.getOrDefault(rootVo.getId(), Collections.emptyList()));
//        }
//
//        return new PageVo(commentVos, commentPage.getTotal());
//    }

    @Override
    public boolean addComment(AddCommentDto addCommentDto) {
        if (!StringUtils.hasText(addCommentDto.getContent())) {
            throw new SystemException(AppHttpCodeEnum.CONTENT_NOT_NULL);
        }

        // 2. 转换 Entity
        Comment comment = commentConverter.toComment(addCommentDto);

        // ----------------- 【核心修复开始】 -----------------
        // 自动计算 rootId，防止前端传错导致评论“消失”
        // 规则：
        // 1. 如果没有回复目标 (toCommentId == -1)，说明是发新根评论 -> rootId = -1
        // 2. 如果有回复目标 (toCommentId != -1)，需要判断目标是"根"还是"子"

        if (addCommentDto.getToCommentId() != -1) {
            // 查询回复的目标评论
            Comment toComment = getById(addCommentDto.getToCommentId());
            if (toComment == null) {
                throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "回复的评论不存在");
            }

            // 判断目标评论的层级
            if (toComment.getRootId() == -1) {
                // 情况 A：回复的是根评论
                // 新评论的 rootId 就是目标评论的 id
                comment.setRootId(toComment.getId());
            } else {
                // 情况 B：回复的是子评论 (楼中楼)
                // 新评论的 rootId 应该是目标评论的 rootId (保持在同一楼层下)
                comment.setRootId(toComment.getRootId());
            }
        } else {
            // 没有回复对象，就是根评论
            comment.setRootId(-1L);
        }
        // ----------------- 【核心修复结束】 -----------------

        // 3. 填充其他字段
        String ip = IpUtils.getIpAddr(request);
        comment.setIp(ip);
        comment.setAddress(ipLocationUtils.getSimpleLocation(ip));
        comment.setLikeCount(0L);
        comment.setStatus(SystemConstants.COMMENT_STATUS_NORMAL);

        return save(comment);
    }

    @Override
    public boolean likeComment(Long commentId) {
        Long userId = SecurityUtils.getUserId();
        String userLikeKey = SystemConstants.REDIS_COMMENT_USER_LIKE_KEY + userId;

        // 1. 判断是否已点赞
        // 注意：这里不能直接用 isMember，因为 key 可能过期了。
        // 如果 key 不存在，说明是冷用户，无需专门去数据库查（反正马上要修改状态了），
        // 或者是缓存过期了。直接操作即可，Redis Set 会自动去重。
        boolean isLiked = redisCache.isMember(userLikeKey, commentId);

        if (isLiked) {
            // --- 取消点赞 ---
            // 1. 减少点赞数
            redisCache.incrementCacheMapCount(SystemConstants.REDIS_COMMENT_LIKE_COUNT_KEY, commentId.toString(), -1);
            // 2. 移除用户点赞记录
            redisCache.removeSetMember(userLikeKey, commentId);

            // 3. 【异步持久化】推入队列：标识为 -1 (取消点赞)
            // 格式：userId:commentId:type (type: 1点赞, 0取消)
            String msg = userId + ":" + commentId + ":0";
            redisCache.setCacheList(SystemConstants.REDIS_LIKE_ASYNC_QUEUE, Collections.singletonList(msg));

        } else {
            // --- 点赞 ---
            // 1. 增加点赞数
            redisCache.incrementCacheMapCount(SystemConstants.REDIS_COMMENT_LIKE_COUNT_KEY, commentId.toString(), 1);
            // 2. 添加用户点赞记录
            redisCache.addSetMember(userLikeKey, commentId);

            // 3. 【异步持久化】推入队列：标识为 1 (点赞)
            String msg = userId + ":" + commentId + ":1";
            redisCache.setCacheList(SystemConstants.REDIS_LIKE_ASYNC_QUEUE, Collections.singletonList(msg));
        }

        // 4. 【核心优化】刷新 TTL
        // 只要用户有操作，就说明他是活跃的，给他的 Key 续期 24 小时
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
        // 使用SLF4J日志，支持日志级别
        if (log.isDebugEnabled()) {
            log.debug("批量查询用户数量: {}, 用户ID列表: {}", users.size(), userIds);
        }

        Map<Long, User> userMap = users.stream().collect(Collectors.toMap(User::getId, u -> u));

        // 3. 内存回填
        for (CommentVo vo : commentVos) {
            // 回填评论者信息
            User createUser = userMap.get(vo.getCreateBy());
            if (createUser != null) {
                vo.setUsername(createUser.getNickName()); // 注意：是 getNickName()
                vo.setAvatar(createUser.getAvatar());
            } else {
                // 如果查不到用户，给个默认值 (防止前端崩坏)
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

        // ----------------- 【新增：点赞信息回填】 -----------------
        // 1. 准备数据
        List<String> commentIds = commentVos.stream()
                .map(vo -> vo.getId().toString())
                .collect(Collectors.toList());

        // 2. 获取当前登录用户 ID (可能未登录)
        Long loginUserId = null;
        try {
            loginUserId = SecurityUtils.getUserId();
        } catch (Exception e) {
            // 未登录，不做处理
        }

        // 3. 批量获取点赞数 (Map<commentId, count>)
        // 注意：这里 redisCache.getMultiCacheMapValue 返回的是 List<Integer>，顺序与 Keys 一致
        List<Integer> likeCounts = redisCache.getMultiCacheMapValue(SystemConstants.REDIS_COMMENT_LIKE_COUNT_KEY, new ArrayList<>(commentIds));

        // 4. 遍历回填
        for (int i = 0; i < commentVos.size(); i++) {
            CommentVo vo = commentVos.get(i);

            // 4.1 回填点赞数
            Integer redisCount = likeCounts.get(i);
            if (redisCount != null) {
                vo.setLikeCount(redisCount.longValue());
            } else {
                // Redis 没数据时，保持数据库查出来的原值 (或者默认为0)
                if (vo.getLikeCount() == null) vo.setLikeCount(0L);
            }

            // 4.2 回填 isLiked 状态
            if (loginUserId != null) {
                String userLikeKey = SystemConstants.REDIS_COMMENT_USER_LIKE_KEY + loginUserId;

                // 【核心改造：Cache Aside 模式】
                // 1. 先判断 Redis 中是否有该用户的点赞数据 (hasKey)
                if (!redisCache.hasKey(userLikeKey)) {
                    // 2. 如果 Key 不存在 (过期了 or 第一次登录)，从 MySQL 加载
                    loadUserLikeDataToRedis(loginUserId);
                }

                // 3. 再判断是否点赞
                boolean isLiked = redisCache.isMember(userLikeKey, vo.getId());
                vo.setIsLiked(isLiked);

                // 4. 顺便续期 (看列表也算活跃)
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
        // 1. 查数据库
        LambdaQueryWrapper<CommentLike> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(CommentLike::getUserId, userId);
        List<CommentLike> likes = commentLikeMapper.selectList(queryWrapper);

        String userLikeKey = SystemConstants.REDIS_COMMENT_USER_LIKE_KEY + userId;

        if (likes.isEmpty()) {
            // 如果没数据，也要存一个空 Set (或特殊值) 防止缓存穿透
            // 这里简单处理：存一个 -1 (无效ID)，设较短过期时间
            redisCache.addSetMember(userLikeKey, -1L);
            redisCache.expire(userLikeKey, 1, TimeUnit.HOURS);
            return;
        }

        // 2. 提取 CommentId
        // 注意：Set操作需要变长参数，这里用循环添加或者转数组
        for (CommentLike like : likes) {
            redisCache.addSetMember(userLikeKey, like.getCommentId());
        }

        // 3. 设置过期时间 (例如 24 小时)
        redisCache.expire(userLikeKey, 24, TimeUnit.HOURS);
    }
}

