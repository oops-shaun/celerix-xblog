package com.celerix.blog.web.controller;

import com.celerix.blog.core.annotation.SystemLog;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.service.LinkService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/link")
@RequiredArgsConstructor
public class LinkController {

    private final LinkService linkService;

    @GetMapping("/linkList")
    @SystemLog(businessName = "分页查询友链列表")
    public ResponseResult<?> linkList(@RequestParam Integer pageNum, @RequestParam Integer pageSize) {
        return ResponseResult.okResult(linkService.linkList(pageNum, pageSize));
    }



}
