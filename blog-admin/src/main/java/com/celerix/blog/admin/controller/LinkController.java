package com.celerix.blog.admin.controller;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.ChangeLinkStatusDto;
import com.celerix.blog.core.domain.dto.LinkDto;
import com.celerix.blog.core.domain.vo.LinkVo;
import com.celerix.blog.core.domain.vo.PageVo;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.service.LinkService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/content/link")
@Api(tags = "友链管理")
public class LinkController {

    private final LinkService linkService;

    @GetMapping("/list")
    @ApiOperation(value = "分页查询友链列表 (模糊查询)")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "pageNum", value = "页号"),
            @ApiImplicitParam(name = "pageSize", value = "每页条数"),
            @ApiImplicitParam(name = "name", value = "友链名"),
            @ApiImplicitParam(name = "status", value = "状态")
    }
    )
    public ResponseResult<?> linkList(Integer pageNum, Integer pageSize, String name, String status) {
        return ResponseResult.okResult(linkService.linkList(pageNum, pageSize, name, status));
    }

    @GetMapping("{linkId}")
    public ResponseResult<?> linkDetail(@PathVariable Integer linkId) {
        return ResponseResult.okResult(linkService.linkDetail(linkId));
    }

    @PostMapping()
    public ResponseResult<?> addLink(@Validated @RequestBody LinkDto linkDto) {
        return linkService.addLink(linkDto)?ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @PutMapping
    public ResponseResult<?> updateLink(@Validated @RequestBody LinkDto linkDto) {
        return linkService.updateLink(linkDto)?ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @DeleteMapping("/{linkIds}")
    public ResponseResult<?> deleteLink(@PathVariable List<Integer> linkIds) {
        return linkService.deleteLink(linkIds)?ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @PutMapping("/changeLinkStatus")
    public ResponseResult<?> changeLinkStatus(@RequestBody ChangeLinkStatusDto changeLinkStatusDto) {
        return linkService.changeLinkStatus(changeLinkStatusDto)?ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

}
