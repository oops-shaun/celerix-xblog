package com.celerix.blog.core.service.impl;

import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.dto.UpdateSiteConfigDto;
import com.celerix.blog.core.domain.entity.SiteConfig;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.exception.SystemException;
import com.celerix.blog.core.mapper.SiteConfigMapper;
import com.celerix.blog.core.service.SiteConfigService;
import com.celerix.blog.core.utils.RedisCache;
import com.celerix.blog.core.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class SiteConfigServiceImpl implements SiteConfigService {

    private final SiteConfigMapper siteConfigMapper;
    private final RedisCache redisCache;

    @Override
    public SiteConfig getSiteConfig() {
        SiteConfig cached = redisCache.getCacheObject(SystemConstants.REDIS_SITE_CONFIG_KEY);
        if (cached != null) {
            return cached;
        }
        SiteConfig config = siteConfigMapper.selectById(1L);
        if (config != null) {
            redisCache.setCacheObject(SystemConstants.REDIS_SITE_CONFIG_KEY, config, 1, TimeUnit.DAYS);
            return config;
        }
        return new SiteConfig();
    }

    @Override
    public void updateSiteConfig(UpdateSiteConfigDto dto) {
        Long userId = SecurityUtils.getUserId();
        if (!SecurityUtils.isAdmin(userId) && !SecurityUtils.hasPermission("system:settings:edit")) {
            throw new SystemException(AppHttpCodeEnum.NO_OPERATOR_AUTH);
        }
        SiteConfig config = new SiteConfig();
        BeanUtils.copyProperties(dto, config);
        config.setId(1L);

        SiteConfig existing = siteConfigMapper.selectById(1L);
        if (existing != null) {
            siteConfigMapper.updateById(config);
        } else {
            siteConfigMapper.insert(config);
        }
        redisCache.deleteObject(SystemConstants.REDIS_SITE_CONFIG_KEY);
        // 同步更新旧的站点名称缓存 key，保证兼容
        if (dto.getSiteName() != null) {
            redisCache.setCacheObject(SystemConstants.REDIS_SITE_NAME_KEY, dto.getSiteName());
        }
    }

    @Override
    public void refreshCache() {
        redisCache.deleteObject(SystemConstants.REDIS_SITE_CONFIG_KEY);
        getSiteConfig();
    }
}
