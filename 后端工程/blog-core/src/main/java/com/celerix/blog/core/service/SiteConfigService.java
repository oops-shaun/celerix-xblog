package com.celerix.blog.core.service;

import com.celerix.blog.core.domain.dto.UpdateSiteConfigDto;
import com.celerix.blog.core.domain.entity.SiteConfig;

public interface SiteConfigService {
    SiteConfig getSiteConfig();

    default String imageUrl(String key) {
        return "https://" + getSiteConfig().getImageDomain() + "/" + key;
    }

    void updateSiteConfig(UpdateSiteConfigDto dto);
    int replaceImageDomain(String newDomain);
    void refreshCache();
}
