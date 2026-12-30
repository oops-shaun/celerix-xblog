package com.celerix.blog.admin.controller;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.AddTagDto;
import com.celerix.blog.core.domain.dto.TagListDto;
import com.celerix.blog.core.domain.dto.UpdateTagDto;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.service.TagService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequiredArgsConstructor
@RequestMapping("/content/tag")
@Tag(name = "标签管理", description = "文章标签的增删改查接口")
public class TagController {

    private final TagService tagService;

    @Operation(
            summary = "分页查询标签列表",
            description = "支持根据标签名称等条件分页查询标签数据"
    )
    @GetMapping("/list")
    public ResponseResult<?> list(
            @Parameter(description = "页码", required = true) @RequestParam Integer pageNum,
            @Parameter(description = "每页条数", required = true) @RequestParam Integer pageSize,
            @Parameter(description = "查询条件对象") TagListDto tagListDto
    ) {
        return ResponseResult.okResult(tagService.pageTagList(pageNum, pageSize, tagListDto));
    }

    @Operation(
            summary = "查询全部标签",
            description = "获取系统中所有标签列表，一般用于下拉选择"
    )
    @GetMapping("/all")
    public ResponseResult<?> listAllTag() {
        return ResponseResult.okResult(tagService.getAllTags());
    }

    @Operation(
            summary = "新增标签",
            description = "新增一个标签，标签名称必须唯一"
    )
    @PostMapping
    public ResponseResult<?> addTag(
            @Parameter(description = "新增的标签数据", required = true)
            @RequestBody @Validated AddTagDto addTagDto
    ) {
        return tagService.addTag(addTagDto)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @Operation(
            summary = "批量删除标签",
            description = "根据标签ID集合批量删除标签"
    )
    @DeleteMapping("/{tagIds}")
    public ResponseResult<?> deleteTagByIds(
            @Parameter(description = "标签ID集合", required = true)
            @PathVariable Set<Integer> tagIds
    ) {
        return tagService.deleteTagByIds(tagIds)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @Operation(
            summary = "查询标签详情",
            description = "根据标签ID获取标签详细信息"
    )
    @GetMapping("/{tagId}")
    public ResponseResult<?> getTagById(
            @Parameter(description = "标签ID", required = true)
            @PathVariable Long tagId
    ) {
        return ResponseResult.okResult(tagService.getTagById(tagId));
    }

    @Operation(
            summary = "更新标签",
            description = "根据标签ID更新标签名称等信息"
    )
    @PutMapping
    public ResponseResult<?> updateTag(
            @Parameter(description = "更新后的标签数据", required = true)
            @RequestBody @Validated UpdateTagDto updateTagDto
    ) {
        return tagService.updateTag(updateTagDto)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }
}
