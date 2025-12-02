package com.celerix.blog.web.controller;

import com.celerix.blog.core.annotation.SystemLog;
import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.service.ArticleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/article")
public class ArticleController {

    private final ArticleService articleService;

    // 分页查询文章列表
    @GetMapping("/articleList")
    public ResponseResult<?> articleList(@RequestParam("pageNum") Integer pageNum, @RequestParam("pageSize") Integer pageSize) {
        return ResponseResult.okResult(articleService.articleList(pageNum, pageSize));
    }
    // 查询热门文章列表

    // 查询文章详情
    @GetMapping("/detail")
    @SystemLog(businessName = "浏览文章详情")
    public ResponseResult<?> getArticleDetail(@RequestParam("id") Long id) {
        return ResponseResult.okResult(articleService.getArticleDetail(id));
    }
}
