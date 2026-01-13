package com.celerix.blog.admin.controller;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.AddArticleDto;
import com.celerix.blog.core.domain.vo.PageVo;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.service.ArticleService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequiredArgsConstructor
@RequestMapping("/content/article")
@Api(tags = "文章管理")
public class ArticleController {

    private final ArticleService articleService;


    @GetMapping("/list")
    @ApiOperation(value = "分页查询文章列表（模糊查询）") // 接口配置
    @ApiImplicitParams({
            @ApiImplicitParam(name = "pageNum", value = "页号"),
            @ApiImplicitParam(name = "pageSize", value = "每页大小"),
            @ApiImplicitParam(name = "title", value = "文章标题"),
            @ApiImplicitParam(name = "summary", value = "文章摘要")
    }
    )
    public ResponseResult<?> list(Integer pageNum, Integer pageSize) {
        return ResponseResult.okResult(articleService.articleList(pageNum, pageSize));
    }

    @GetMapping("/{articleId}")
    @ApiOperation(value = "获取文章详情") // 接口配置
    @ApiImplicitParam(name = "articleId", value = "文章id")
    public ResponseResult<?> getArticleDetail(@PathVariable Long articleId) {
        return ResponseResult.okResult(articleService.getArticleDetail(articleId));
    }

    @PostMapping
    @ApiOperation(value = "添加文章") // 接口配置
    public ResponseResult<?> add(@Validated @RequestBody AddArticleDto article){
        return articleService.add(article)?ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @PutMapping()
    @ApiOperation(value = "更新文章")
    public ResponseResult<?> update(@Validated@RequestBody AddArticleDto articleDto){
        return articleService.update(articleDto)?ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @DeleteMapping("/{articleIds}")
    @ApiOperation(value = "删除文章")
    @ApiImplicitParam(name = "articleIds", value = "文章id（支持多个id）")
    public ResponseResult<?> delete(@PathVariable Set<Integer> articleIds) {
        return articleService.delete(articleIds)?ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }


    
}
