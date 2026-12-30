package com.celerix.blog.core.service;

import com.celerix.blog.core.domain.vo.SiteInfoVo;

public interface SiteStatsService {
    SiteInfoVo getSiteInfo();
    void recordVisit();
    /** @deprecated 请使用 SiteConfigService.updateSiteConfig() */
    @Deprecated
    void updateSiteName(String siteName);
}
