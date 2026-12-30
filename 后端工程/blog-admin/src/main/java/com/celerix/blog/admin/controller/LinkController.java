package com.celerix.blog.admin.controller;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.ChangeLinkStatusDto;
import com.celerix.blog.core.domain.dto.LinkDto;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.service.LinkService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/content/link")
@Tag(name = "友链管理", description = "友链增删改查、审核状态变更接口")
public class LinkController {

    private final LinkService linkService;

    @Operation(
            summary = "分页查询友链列表",
            description = "支持按名称模糊查询与按状态过滤"
    )
    @GetMapping("/list")
    public ResponseResult<?> linkList(
            @Parameter(description = "页号", required = true) @RequestParam Integer pageNum,
            @Parameter(description = "每页条数", required = true) @RequestParam Integer pageSize,
            @Parameter(description = "友链名称") @RequestParam(required = false) String name,
            @Parameter(description = "状态 (0审核通过, 1审核未通过, 2待审核)") @RequestParam(required = false) String status
    ) {
        return ResponseResult.okResult(linkService.linkList(pageNum, pageSize, name, status));
    }

    @Operation(summary = "获取友链详情")
    @GetMapping("/{linkId}")
    public ResponseResult<?> linkDetail(
            @Parameter(description = "友链ID", required = true)
            @PathVariable Integer linkId
    ) {
        return ResponseResult.okResult(linkService.linkDetail(linkId));
    }

    @Operation(summary = "新增友链")
    @PostMapping
    public ResponseResult<?> addLink(
            @Validated @RequestBody LinkDto linkDto
    ) {
        return linkService.addLink(linkDto)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @Operation(summary = "修改友链")
    @PutMapping
    public ResponseResult<?> updateLink(
            @Validated @RequestBody LinkDto linkDto
    ) {
        return linkService.updateLink(linkDto)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @Operation(
            summary = "批量删除友链",
            description = "ID集合以逗号分隔，例如：1,2,3"
    )
    @DeleteMapping("/{linkIds}")
    public ResponseResult<?> deleteLink(
            @Parameter(description = "友链ID集合", required = true)
            @PathVariable List<Integer> linkIds
    ) {
        return linkService.deleteLink(linkIds)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @Operation(summary = "修改友链状态", description = "用于友链的审核通过或禁用")
    @PutMapping("/changeLinkStatus")
    public ResponseResult<?> changeLinkStatus(
            @RequestBody ChangeLinkStatusDto changeLinkStatusDto
    ) {
        return linkService.changeLinkStatus(changeLinkStatusDto)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

}
