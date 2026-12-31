package com.celerix.blog.core.service.impl;

import com.celerix.blog.core.config.R2Config;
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

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class SiteConfigServiceImpl implements SiteConfigService {

    private final SiteConfigMapper siteConfigMapper;
    private final RedisCache redisCache;
    private final JdbcTemplate jdbcTemplate;
    private final R2Config r2Config;

    @Override
    public String imageUrl(String key) {
        if (r2Config.isLocalStorage()) {
            return r2Config.getEndpoint() + "/" + r2Config.getBucket() + "/" + key;
        }
        return SiteConfigService.super.imageUrl(key);
    }

    @Override
    public SiteConfig getSiteConfig() {
        SiteConfig config = redisCache.getCacheObject(SystemConstants.REDIS_SITE_CONFIG_KEY);
        if (config == null) {
            config = siteConfigMapper.selectById(1L);
            if (config == null) {
                config = new SiteConfig();
            } else {
                redisCache.setCacheObject(SystemConstants.REDIS_SITE_CONFIG_KEY, config, 1, TimeUnit.DAYS);
            }
        }
        config.setImageDomain(ImageDomains.host(StringUtils.hasText(config.getImageDomain())
                ? config.getImageDomain() : r2Config.getDomain()));
        return config;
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
        if (!SecurityUtils.isAdmin()) {
            throw new SystemException(AppHttpCodeEnum.NO_OPERATOR_AUTH);
        }

        String newHost = ImageDomains.host(newDomain);
        SiteConfig config = siteConfigMapper.selectById(1L);
        String previous = config != null && StringUtils.hasText(config.getImageDomain())
                ? config.getImageDomain() : r2Config.getDomain();
        ImageDomains domains = new ImageDomains(ImageDomains.host(previous), newHost,
                r2Config.getLegacyDomains(), r2Config.getLegacyAvatarUrl());
        int changed = migrateImages(domains, "blog_article", "thumbnail", "content")
                + migrateImages(domains, "sys_user", "avatar", null)
                + migrateImages(domains, "site_config", "site_logo", "site_favicon")
                + migrateImages(domains, "blog_link", "logo", null);

        SiteConfig update = new SiteConfig();
        update.setId(1L);
        update.setImageDomain(newHost);
        if (config == null) {
            siteConfigMapper.insert(update);
        } else if (!newHost.equals(config.getImageDomain())) {
            siteConfigMapper.updateById(update);
        }
        redisCache.invalidateAfterCommit(SystemConstants.REDIS_SITE_CONFIG_KEY,
                SystemConstants.REDIS_HOT_ARTICLE_LIST_KEY, SystemConstants.REDIS_LINK_LIST_KEY);
        return changed;
    }

    // 表名和列名仅取自上面的固定调用。分批锁定，防止覆盖同时提交的编辑。
    private int migrateImages(ImageDomains domains, String table, String first, String second) {
        String columns = first + (second == null ? "" : ", " + second);
        String select = "SELECT id, " + columns + " FROM " + table
                + " WHERE del_flag = 0 AND id > ? ORDER BY id LIMIT 100 FOR UPDATE";
        String update = "UPDATE " + table + " SET " + first + " = ?"
                + (second == null ? "" : ", " + second + " = ?") + " WHERE id = ?";
        long lastId = 0;
        int changed = 0;
        List<Map<String, Object>> rows;
        do {
            rows = jdbcTemplate.queryForList(select, lastId);
            for (Map<String, Object> row : rows) {
                lastId = ((Number) row.get("id")).longValue();
                String oldUrl = (String) row.get(first);
                String oldOther = second == null ? null : (String) row.get(second);
                String url = domains.url(oldUrl);
                String other = "content".equals(second) ? domains.content(oldOther) : domains.url(oldOther);
                if (!Objects.equals(oldUrl, url) || !Objects.equals(oldOther, other)) {
                    changed += second == null ? jdbcTemplate.update(update, url, lastId)
                            : jdbcTemplate.update(update, url, other, lastId);
                }
            }
        } while (rows.size() == 100);
        return changed;
    }

    @Override
    public void refreshCache() {
        redisCache.deleteObject(SystemConstants.REDIS_SITE_CONFIG_KEY);
        getSiteConfig();
    }
}
