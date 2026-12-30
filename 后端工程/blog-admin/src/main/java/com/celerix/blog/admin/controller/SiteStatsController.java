package com.celerix.blog.admin.controller;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.UpdateImageDomainDto;
import com.celerix.blog.core.domain.dto.UpdateSiteConfigDto;
import com.celerix.blog.core.domain.entity.SiteConfig;
import com.celerix.blog.core.domain.vo.SiteInfoVo;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.service.ArticleService;
import com.celerix.blog.core.service.SiteConfigService;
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
    private final SiteConfigService siteConfigService;
    private final ArticleService articleService;

    @Operation(summary = "获取全站统计信息")
    @GetMapping("/info")
    public ResponseResult<SiteInfoVo> getSiteInfo() {
        return ResponseResult.okResult(siteStatsService.getSiteInfo());
    }

    @Operation(summary = "获取完整站点配置")
    @GetMapping("/config")
    public ResponseResult<SiteConfig> getSiteConfig() {
        return ResponseResult.okResult(siteConfigService.getSiteConfig());
    }

    @Operation(summary = "更新站点配置")
    @PutMapping("/config")
    public ResponseResult<?> updateSiteConfig(@RequestBody UpdateSiteConfigDto dto) {
        if (dto.getSiteName() == null || dto.getSiteName().trim().isEmpty()) {
            return ResponseResult.errorResult(AppHttpCodeEnum.SITE_NAME_NOT_NULL);
        }
        siteConfigService.updateSiteConfig(dto);
        return ResponseResult.okResult();
    }

    @Operation(summary = "一键更新所有图片链接的域名")
    @PutMapping("/image-domain")
    public ResponseResult<Integer> updateImageDomain(@RequestBody UpdateImageDomainDto dto) {
        if (dto.getImageDomain() == null || dto.getImageDomain().trim().isEmpty()) {
            return ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR.getCode(), "图片域名不能为空");
        }
        int count = siteConfigService.replaceImageDomain(dto.getImageDomain());
        articleService.syncAllArticleToEs();
        return ResponseResult.okResult(count);
    }

    @Operation(summary = "设置站点名称")
    @PutMapping("/name")
    @Deprecated
    public ResponseResult<?> updateSiteName(@RequestParam String siteName) {
        if (siteName == null || siteName.trim().isEmpty()) {
            return ResponseResult.errorResult(AppHttpCodeEnum.SITE_NAME_NOT_NULL);
        }
        siteStatsService.updateSiteName(siteName);
        return ResponseResult.okResult();
    }
}
