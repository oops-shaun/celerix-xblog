package com.celerix.blog.web.controller;

import com.celerix.blog.core.annotation.SystemLog;
import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.vo.ArticleSearchVo;
import com.celerix.blog.core.domain.vo.HotArticleVo;
import com.celerix.blog.core.domain.vo.PageVo;
import com.celerix.blog.core.service.ArticleService;
import com.celerix.blog.core.service.EsSearchService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/article")
public class ArticleController {

    private final ArticleService articleService;
    private final EsSearchService esSearchService;

    // 根据分类名分页查询文章列表
    @GetMapping("/categoryId")
    @SystemLog(businessName = "分类名分页查询文章列表")
    public ResponseResult<?> articleListByCategoryId(@RequestParam("categoryId") Long categoryId, @RequestParam("pageNum") Integer pageNum, @RequestParam("pageSize") Integer pageSize) {
        return ResponseResult.okResult(articleService.articleListByCategoryId(categoryId, pageNum, pageSize));
    }

    // 根据标签名分页查询文章列表
    @GetMapping("/tagId")
    @SystemLog(businessName = "标签名分页查询文章列表")
    public ResponseResult<?> articleListByTagId(@RequestParam("tagId") Long tagId, @RequestParam("pageNum") Integer pageNum, @RequestParam("pageSize") Integer pageSize) {
        return ResponseResult.okResult(articleService.articleListByTagId(tagId, pageNum, pageSize));
    }
    // 分页查询文章列表
    @GetMapping("/articleList")
    public ResponseResult<?> articleList(@RequestParam("pageNum") Integer pageNum, @RequestParam("pageSize") Integer pageSize) {
        return ResponseResult.okResult(articleService.articleList(pageNum, pageSize));
    }
    // 查询热门文章列表

    // 查询文章详情
    @GetMapping("/detail")
    @SystemLog(businessName = "浏览文章详情")
    public ResponseResult<?> getArticleDetail(@RequestParam("id") Long id,
                                              @RequestParam(required = false) Long tagId,
                                              @RequestParam(required = false) Long categoryId) {
        return ResponseResult.okResult(articleService.getArticleDetail(id, tagId, categoryId));
    }

    @GetMapping("/hotArticleList")
    @SystemLog(businessName = "查询热门文章")
    public ResponseResult<?> hotArticleList() {
        // 1. 调用 Service 获取纯数据
        List<HotArticleVo> list = articleService.getHotArticleList();

        // 2. 在这里统一封装成 JSON 响应结构
        return ResponseResult.okResult(list);
    }

    @Operation(summary = "文章搜索(ES高亮)")
    @GetMapping("/search")
    public ResponseResult<?> searchArticle(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        return ResponseResult.okResult(esSearchService.searchArticle(keyword, pageNum, pageSize));
    }

}
