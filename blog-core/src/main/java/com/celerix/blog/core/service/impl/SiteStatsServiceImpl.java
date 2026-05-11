package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.entity.Article;
import com.celerix.blog.core.domain.entity.Category;
import com.celerix.blog.core.domain.entity.Tag;
import com.celerix.blog.core.domain.vo.SiteInfoVo;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.exception.SystemException;
import com.celerix.blog.core.mapper.ArticleMapper;
import com.celerix.blog.core.mapper.CategoryMapper;
import com.celerix.blog.core.mapper.TagMapper;
import com.celerix.blog.core.mapper.UserMapper;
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

    @Value("${xblog.launch-date}")
    private String launchDateStr;

    @Override
    public SiteInfoVo getSiteInfo() {
        SiteInfoVo vo = new SiteInfoVo();

        // [新增] 读取站点名称，如果没有设置则给一个默认值
        String siteName = redisCache.getCacheObject(SystemConstants.REDIS_SITE_NAME_KEY);
        vo.setSiteName(siteName != null ? siteName : "个人博客");

        // 1. 基础内容统计 (文章/分类/标签)
        Map<String, String> statsMap = redisCache.getCacheMap(SystemConstants.REDIS_SITE_STATS_KEY);
        if (statsMap == null || statsMap.isEmpty()) {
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
        }
        vo.setArticleCount(Long.valueOf(statsMap.get(SystemConstants.STATS_ARTICLE_COUNT)));
        vo.setTagCount(Long.valueOf(statsMap.get(SystemConstants.STATS_TAG_COUNT)));
        vo.setCategoryCount(Long.valueOf(statsMap.get(SystemConstants.STATS_CATEGORY_COUNT)));

        // 2. 注册用户数 (实时查询)
        vo.setUserCount(userMapper.selectCount(null));

        // 3. 访问量统计
        // 总访问量
        Integer totalViews = redisCache.getCacheObject(SystemConstants.REDIS_SITE_TOTAL_VIEWS);
        vo.setTotalViews(totalViews != null ? totalViews.longValue() : 0L);

        // 今日访问量 (从 HyperLogLog 中读取当前基数)
        String uvKey = "site:uv:" + LocalDate.now().toString();
        Long todayUV = redisCache.redisTemplate.opsForHyperLogLog().size(uvKey);
        vo.setTodayViews(todayUV != null ? todayUV : 0L);

        // 4. 运行天数与更新时间
        LocalDate launchDate = LocalDate.parse(launchDateStr, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        vo.setRunningDays(Math.max(ChronoUnit.DAYS.between(launchDate, LocalDate.now()), 1L));

        Article lastArticle = articleMapper.selectOne(new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, SystemConstants.ARTICLE_STATUS_NORMAL)
                .orderByDesc(Article::getCreateTime).last("LIMIT 1"));
        vo.setLastUpdateTime(lastArticle != null ? lastArticle.getCreateTime() : null);

        return vo;
    }

    @Override
    public void recordVisit() {
        try {
            // 1. 获取当前请求
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes == null) return;
            HttpServletRequest request = attributes.getRequest();

            // 2. 获取真实 IP (安全起见，如果在 Cloudflare/Nginx 之后，这里最好配合真实的代理头或者直接在 Nginx 层面封禁恶意 IP)
            String ip = request.getHeader("X-Forwarded-For");
            if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                ip = request.getRemoteAddr();
            }

            // 3. 构建当天的 UV Key (例如: site:uv:2026-05-08)
            String today = LocalDate.now().toString();
            String uvKey = "site:uv:" + today;

            // 4. 【核心升级】：使用 HyperLogLog 存入 IP。
            // 返回值 added > 0 表示这个 IP 导致了基数估算的改变（即大概率是今天第一次来的新 IP）
            Long added = redisCache.redisTemplate.opsForHyperLogLog().add(uvKey, ip);

            // 5. 只有判定为新访客时，总访问量才 +1
            if (added != null && added > 0L) {
                redisCache.redisTemplate.opsForValue().increment(SystemConstants.REDIS_SITE_TOTAL_VIEWS);
            }

            // 6. 清理机制：为当天的 UV Key 设置过期时间 (比如保存 2 天)，释放内存
            redisCache.redisTemplate.expire(uvKey, 2, TimeUnit.DAYS);

        } catch (Exception e) {
            // 降级处理：统计报错绝不影响主业务
            e.printStackTrace();
        }
    }

    // [新增] 实现更新站点名称的方法
    @Override
    public void updateSiteName(String siteName) {
        // 1. 获取当前登录用户（假设使用了 SecurityUtils 工具类）
        Long userId = SecurityUtils.getUserId();

        // 2. 校验是否为管理员 (通常管理员 ID 为 1，或通过角色判断)
        if (!SecurityUtils.isAdmin(userId)) {
            throw new SystemException(AppHttpCodeEnum.NO_OPERATOR_AUTH);
        }
        // 存入 Redis，这里不设置过期时间，使其永久有效
        redisCache.setCacheObject(SystemConstants.REDIS_SITE_NAME_KEY, siteName);
    }
}