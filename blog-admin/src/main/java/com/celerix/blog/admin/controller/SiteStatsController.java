package com.celerix.blog.admin.controller;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.vo.SiteInfoVo;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.service.SiteStatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/site")
@Tag(name = "站点统计管理", description = "获取全站基础信息、运行天数、访问量统计等")
public class SiteStatsController {

    private final SiteStatsService siteStatsService;

    @Operation(summary = "获取全站统计信息")
    @GetMapping("/info")
    public ResponseResult<SiteInfoVo> getSiteInfo() {
        return ResponseResult.okResult(siteStatsService.getSiteInfo());
    }

    // 新增：设置站点名称
    @Operation(summary = "设置站点名称")
    @PutMapping("/name")
    public ResponseResult<?> updateSiteName(@RequestParam String siteName) {
        if (siteName == null || siteName.trim().isEmpty()) {
            return ResponseResult.errorResult(AppHttpCodeEnum.SITE_NAME_NOT_NULL); // 根据你的 AppHttpCodeEnum 调整错误码
        }
        siteStatsService.updateSiteName(siteName);
        return ResponseResult.okResult();
    }
}
