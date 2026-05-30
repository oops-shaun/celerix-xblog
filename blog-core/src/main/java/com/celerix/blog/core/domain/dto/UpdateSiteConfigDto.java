package com.celerix.blog.core.domain.dto;

import lombok.Data;

@Data
public class UpdateSiteConfigDto {
    private String siteName;
    private String siteLogo;
    private String siteFavicon;
    private String siteDescription;
    private String siteKeywords;
    private String authorName;
    private String authorIntro;
    private String icpNumber;
    private String footerText;
    private String githubUrl;
    private String extraSocial;
}
