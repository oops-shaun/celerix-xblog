package com.celerix.blog.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SiteInfoVo {
    // 站点配置字段
    private String siteName;
    private String siteLogo;
    private String imageDomain;
    private String imageBaseUrl;
    private String siteFavicon;
    private String siteDescription;
    private String siteKeywords;
    private String authorName;
    private String authorIntro;
    private String icpNumber;
    private String footerText;
    private String githubUrl;
    // 统计字段
    private Long articleCount;
    private Long categoryCount;
    private Long tagCount;
    private Long totalViews;
    private Long todayViews;
    private Long userCount;
    private Long runningDays;
    private Date lastUpdateTime;
}
