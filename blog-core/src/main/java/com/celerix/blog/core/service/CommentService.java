package com.celerix.blog.core.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.celerix.blog.core.domain.dto.AddCommentDto;
import com.celerix.blog.core.domain.dto.CommentListDto;
import com.celerix.blog.core.domain.entity.Comment;
import com.celerix.blog.core.domain.vo.PageVo;


/**
 * 评论表(Comment)表服务接口
 *
 * @author celerix
 * @since 2025-12-03 22:10:55
 */
public interface CommentService extends IService<Comment> {

    PageVo getCommentList(String commentType, Long articleId, Integer pageNum, Integer pageSize);

    boolean addComment(AddCommentDto addCommentDto);

    boolean likeComment(Long commentId);
}

