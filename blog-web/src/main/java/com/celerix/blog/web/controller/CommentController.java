package com.celerix.blog.web.controller;

import com.celerix.blog.core.annotation.SystemLog;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.AddCommentDto;
import com.celerix.blog.core.service.CommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/comment")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @GetMapping("/commentList")
    public ResponseResult<?> commentList(Long articleId, Integer pageNum, Integer pageSize) {
        return ResponseResult.okResult(commentService.getCommentList(SystemConstants.ARTICLE_COMMENT, articleId, pageNum, pageSize));
    }

    @GetMapping("/linkCommentList")
    @SystemLog(businessName = "查询友链评论")
    public ResponseResult<?> linkCommentList(Integer pageNum, Integer pageSize) {
        return ResponseResult.okResult(commentService.getCommentList(SystemConstants.LINK_COMMENT, null, pageNum, pageSize));
    }

    @PostMapping
    @SystemLog(businessName = "发表评论")
    public ResponseResult<?> addComment(@RequestBody @Validated AddCommentDto addCommentDto) {
        return ResponseResult.okResult(commentService.addComment(addCommentDto));
    }

    @PostMapping("/like")
    @SystemLog(businessName = "点赞评论")
    public ResponseResult<?> likeComment(@RequestParam Long commentId) {
        return ResponseResult.okResult(commentService.likeComment(commentId));
    }
}
