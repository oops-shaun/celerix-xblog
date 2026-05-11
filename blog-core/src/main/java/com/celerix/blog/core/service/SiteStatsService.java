package com.celerix.blog.core.service;

import com.celerix.blog.core.domain.vo.SiteInfoVo;

public interface SiteStatsService {
    SiteInfoVo getSiteInfo();
    void recordVisit();
    // 新增：更新站点名称
    void updateSiteName(String siteName);
}
