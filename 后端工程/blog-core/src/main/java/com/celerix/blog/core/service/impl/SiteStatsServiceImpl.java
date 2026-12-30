package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.dto.UpdateSiteConfigDto;
import com.celerix.blog.core.domain.entity.Article;
import com.celerix.blog.core.domain.entity.Category;
import com.celerix.blog.core.domain.entity.Tag;
import com.celerix.blog.core.domain.entity.SiteConfig;
import com.celerix.blog.core.domain.vo.SiteInfoVo;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.exception.SystemException;
import com.celerix.blog.core.mapper.ArticleMapper;
import com.celerix.blog.core.mapper.CategoryMapper;
import com.celerix.blog.core.mapper.TagMapper;
import com.celerix.blog.core.mapper.UserMapper;
import com.celerix.blog.core.service.SiteConfigService;
import com.celerix.blog.core.service.SiteStatsService;
import com.celerix.blog.core.utils.RedisCache;
import com.celerix.blog.core.utils.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class SiteStatsServiceImpl implements SiteStatsService {

    private final RedisCache redisCache;
    private final ArticleMapper articleMapper;
    private final CategoryMapper categoryMapper;
    private final TagMapper tagMapper;
    private final UserMapper userMapper;
    private final SiteConfigService siteConfigService;

    @Value("${xblog.launch-date}")
    private String launchDateStr;

    @Override
    public SiteInfoVo getSiteInfo() {
        SiteInfoVo vo = new SiteInfoVo();

        // 从 SiteConfig 读取站点配置（数据库持久化 + Redis 缓存）
        SiteConfig siteConfig = siteConfigService.getSiteConfig();
        String siteName = siteConfig.getSiteName();
        if (siteName == null || siteName.isEmpty()) {
            siteName = redisCache.getCacheObject(SystemConstants.REDIS_SITE_NAME_KEY);
        }
        vo.setSiteName(siteName != null ? siteName : "个人博客");
        vo.setSiteLogo(siteConfig.getSiteLogo());
        vo.setImageDomain(siteConfig.getImageDomain());
        vo.setImageBaseUrl(siteConfigService.imageUrl(""));
        vo.setSiteFavicon(siteConfig.getSiteFavicon());
        vo.setSiteDescription(siteConfig.getSiteDescription());
        vo.setSiteKeywords(siteConfig.getSiteKeywords());
        vo.setAuthorName(siteConfig.getAuthorName());
        vo.setAuthorIntro(siteConfig.getAuthorIntro());
        vo.setIcpNumber(siteConfig.getIcpNumber());
        vo.setFooterText(siteConfig.getFooterText());
        vo.setGithubUrl(siteConfig.getGithubUrl());

        // 1. 基础内容统计 (文章/分类/标签)
        Map<String, String> statsMap = redisCache.getCacheMap(SystemConstants.REDIS_SITE_STATS_KEY);
        if (statsMap == null || statsMap.get(SystemConstants.STATS_ARTICLE_COUNT) == null
                || statsMap.get(SystemConstants.STATS_TAG_COUNT) == null
                || statsMap.get(SystemConstants.STATS_CATEGORY_COUNT) == null) {
            statsMap = new HashMap<>();
            long articleCount = articleMapper.selectCount(new LambdaQueryWrapper<Article>()
                    .eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL));
            long categoryCount = categoryMapper.selectCount(new LambdaQueryWrapper<Category>()
                    .eq(Category::getStatus, SystemConstants.CATEGORY_STATUS_NORMAL));
            long tagCount = tagMapper.selectCount(null);

            statsMap.put(SystemConstants.STATS_ARTICLE_COUNT, String.valueOf(articleCount));
            statsMap.put(SystemConstants.STATS_CATEGORY_COUNT, String.valueOf(categoryCount));
            statsMap.put(SystemConstants.STATS_TAG_COUNT, String.valueOf(tagCount));
            redisCache.setCacheMap(SystemConstants.REDIS_SITE_STATS_KEY, statsMap);
            redisCache.expire(SystemConstants.REDIS_SITE_STATS_KEY, 24 * 60 * 60);
        }
        vo.setArticleCount(Long.valueOf(statsMap.get(SystemConstants.STATS_ARTICLE_COUNT)));
        vo.setTagCount(Long.valueOf(statsMap.get(SystemConstants.STATS_TAG_COUNT)));
        vo.setCategoryCount(Long.valueOf(statsMap.get(SystemConstants.STATS_CATEGORY_COUNT)));

        // 2. 注册用户数 (实时查询)
        vo.setUserCount(userMapper.selectCount(null));

        // 3. 访问量统计
        Number totalViews = redisCache.getCacheObject(SystemConstants.REDIS_SITE_TOTAL_VIEWS);
        vo.setTotalViews(totalViews != null ? totalViews.longValue() : 0L);

        String uvKey = "site:uv:" + LocalDate.now().toString();
        Long todayUV = redisCache.redisTemplate.opsForHyperLogLog().size(uvKey);
        vo.setTodayViews(todayUV != null ? todayUV : 0L);

        // 4. 运行天数与更新时间
        LocalDate launchDate = LocalDate.parse(launchDateStr, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        vo.setRunningDays(Math.max(ChronoUnit.DAYS.between(launchDate, LocalDate.now()), 1L));

        // 🌟 按更新时间倒序，准确反映最后更新状态
        Article lastArticle = articleMapper.selectOne(new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL)
                .last("ORDER BY COALESCE(update_time, create_time) DESC, id DESC LIMIT 1"));

        if (lastArticle != null) {
            vo.setLastUpdateTime(lastArticle.getUpdateTime() != null ? lastArticle.getUpdateTime() : lastArticle.getCreateTime());
        } else {
            vo.setLastUpdateTime(null);
        }

        return vo;
    }

    @Override
    public void recordVisit() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes == null) return;
            HttpServletRequest request = attributes.getRequest();

            String ip = request.getHeader("X-Forwarded-For");
            if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                ip = request.getRemoteAddr();
            }

            String today = LocalDate.now().toString();
            String uvKey = "site:uv:" + today;

            Long added = redisCache.redisTemplate.opsForHyperLogLog().add(uvKey, ip);

            if (added != null && added > 0L) {
                redisCache.redisTemplate.opsForValue().increment(SystemConstants.REDIS_SITE_TOTAL_VIEWS);
            }

            redisCache.redisTemplate.expire(uvKey, 2, TimeUnit.DAYS);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void updateSiteName(String siteName) {
        Long userId = SecurityUtils.getUserId();
        if (!SecurityUtils.isAdmin(userId)) {
            throw new SystemException(AppHttpCodeEnum.NO_OPERATOR_AUTH);
        }
        UpdateSiteConfigDto dto = new UpdateSiteConfigDto();
        dto.setSiteName(siteName);
        siteConfigService.updateSiteConfig(dto);
    }
}