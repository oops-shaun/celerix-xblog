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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class SiteConfigServiceImpl implements SiteConfigService {

    private final SiteConfigMapper siteConfigMapper;
    private final RedisCache redisCache;
    private final JdbcTemplate jdbcTemplate;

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
    @Transactional
    public int replaceImageDomain(String newDomain) {
        Long userId = SecurityUtils.getUserId();
        if (!SecurityUtils.isAdmin(userId) && !SecurityUtils.hasPermission("system:settings:edit")) {
            throw new SystemException(AppHttpCodeEnum.NO_OPERATOR_AUTH);
        }

        String newHost = normalizeDomain(newDomain);
        if (!StringUtils.hasText(newHost)) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "图片域名不能为空");
        }

        // 旧域名 = 当前已存储域名（首次为空回退历史域名）+ 已退役的上传域名
        Set<String> oldHosts = new LinkedHashSet<>();
        String stored = normalizeDomain(getSiteConfig().getImageDomain());
        oldHosts.add(StringUtils.hasText(stored) ? stored : "oss.example.net");
        oldHosts.add("oss.example.org");
        oldHosts.remove(newHost);

        int total = 0;
        for (String oldHost : oldHosts) {
            if (!StringUtils.hasText(oldHost)) {
                continue;
            }
            total += jdbcTemplate.update(
                    "UPDATE blog_article SET content = REPLACE(content, ?, ?), thumbnail = REPLACE(thumbnail, ?, ?) WHERE del_flag = 0",
                    oldHost, newHost, oldHost, newHost);
            total += jdbcTemplate.update(
                    "UPDATE sys_user SET avatar = REPLACE(avatar, ?, ?) WHERE del_flag = 0",
                    oldHost, newHost);
            total += jdbcTemplate.update(
                    "UPDATE site_config SET site_logo = REPLACE(site_logo, ?, ?), site_favicon = REPLACE(site_favicon, ?, ?) WHERE del_flag = 0",
                    oldHost, newHost, oldHost, newHost);
            total += jdbcTemplate.update(
                    "UPDATE blog_link SET logo = REPLACE(logo, ?, ?) WHERE del_flag = 0",
                    oldHost, newHost);
        }

        SiteConfig config = new SiteConfig();
        config.setId(1L);
        config.setImageDomain(newHost);
        if (siteConfigMapper.selectById(1L) != null) {
            siteConfigMapper.updateById(config);
        } else {
            siteConfigMapper.insert(config);
        }
        redisCache.deleteObject(SystemConstants.REDIS_SITE_CONFIG_KEY);
        return total;
    }

    private String normalizeDomain(String domain) {
        if (!StringUtils.hasText(domain)) {
            return "";
        }
        String d = domain.trim();
        if (d.startsWith("http://")) {
            d = d.substring("http://".length());
        } else if (d.startsWith("https://")) {
            d = d.substring("https://".length());
        }
        while (d.endsWith("/")) {
            d = d.substring(0, d.length() - 1);
        }
        return d.trim();
    }

    @Override
    public void refreshCache() {
        redisCache.deleteObject(SystemConstants.REDIS_SITE_CONFIG_KEY);
        getSiteConfig();
    }
}
