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

    @GetMapping("/rootArticleCommentList")
    @SystemLog(businessName = "分页查询文章根评论")
    public ResponseResult<?> rootArticleCommentList(@RequestParam Long articleId, @RequestParam Integer pageNum, @RequestParam Integer pageSize) {
        return ResponseResult.okResult(commentService.getRootCommentList(SystemConstants.ARTICLE_COMMENT, articleId, pageNum, pageSize));
    }

    @GetMapping("/rootLinkCommentList")
    @SystemLog(businessName = "分页查询友链根评论")
    public ResponseResult<?> rootLinkCommentList(@RequestParam Integer pageNum, @RequestParam Integer pageSize) {
        return ResponseResult.okResult(commentService.getRootCommentList(SystemConstants.LINK_COMMENT, null, pageNum, pageSize));
    }

    @GetMapping("/childrenCommentList")
    @SystemLog(businessName = "分页查询文章子评论")
    public ResponseResult<?> childrenCommentList(@RequestParam Long rootId, @RequestParam Integer pageNum, @RequestParam Integer pageSize) {
        return ResponseResult.okResult(commentService.getChildrenCommentList(rootId, pageNum, pageSize));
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
