package com.celerix.blog.admin.controller;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.AddArticleDto;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.service.ArticleService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequiredArgsConstructor
@RequestMapping("/content/article")
@Tag(name = "文章管理", description = "文章的发布、修改、查询与批量删除接口")
public class ArticleController {

    private final ArticleService articleService;

    @Operation(summary = "全量同步正常文章到ES索引")
    @GetMapping("/sync-es")
    public ResponseResult<?> syncToEs() {
        articleService.syncAllArticleToEs();
        return ResponseResult.okResult(200,"全量同步任务已提交到后台执行，请稍后查看搜索结果！");
    }

    @Operation(summary = "分页查询文章列表", description = "可根据标题、摘要进行模糊搜索")
    @GetMapping("/list")
    public ResponseResult<?> list(
            @Parameter(description = "页号", required = true) @RequestParam Integer pageNum,
            @Parameter(description = "每页大小", required = true) @RequestParam Integer pageSize,
            @Parameter(description = "文章标题") @RequestParam(required = false) String title,
            @Parameter(description = "文章摘要") @RequestParam(required = false) String summary
    ) {
        return ResponseResult.okResult(articleService.listAll(pageNum, pageSize, title, summary));
    }

    @Operation(summary = "获取文章详情", description = "根据文章ID查询详情用于编辑回显")
    @GetMapping("/{articleId}")
    public ResponseResult<?> getArticleDetail(
            @Parameter(description = "文章 ID", required = true)
            @PathVariable Long articleId
    ) {
        return ResponseResult.okResult(articleService.getArticleDetailForAdmin(articleId));
    }

    @Operation(summary = "添加文章")
    @PostMapping
    public ResponseResult<?> add(
            @Validated @RequestBody AddArticleDto article
    ) {
        return articleService.add(article)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @Operation(summary = "更新文章")
    @PutMapping
    public ResponseResult<?> update(
            @Validated @RequestBody AddArticleDto articleDto
    ) {
        return articleService.update(articleDto)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @Operation(summary = "删除文章", description = "支持批量删除（路径中传多个ID，例如 1,2,3）")
    @DeleteMapping("/{articleIds}")
    public ResponseResult<?> delete(
            @Parameter(description = "文章 ID 集合", required = true)
            @PathVariable Set<Integer> articleIds
    ) {
        return articleService.delete(articleIds)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }
}
