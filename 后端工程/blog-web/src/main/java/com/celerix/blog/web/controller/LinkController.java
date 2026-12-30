package com.celerix.blog.web.controller;

import com.celerix.blog.core.annotation.SystemLog;
import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.SubmitLinkDto;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.service.LinkService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/link")
@RequiredArgsConstructor
public class LinkController {

    private final LinkService linkService;

    @GetMapping("/linkList")
    @SystemLog(businessName = "分页查询友链列表")
    public ResponseResult<?> linkList(@RequestParam Integer pageNum, @RequestParam Integer pageSize) {
        return ResponseResult.okResult(linkService.list(pageNum, pageSize));
    }

    @PostMapping("/submit")
    @SystemLog(businessName = "提交友链")
    public ResponseResult<?> submitLink(@RequestBody @Validated SubmitLinkDto submitLinkDto) {
        return linkService.submitLink(submitLinkDto)?ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }



}
