package com.celerix.blog.web.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.celerix.blog.core.domain.entity.Article;
import com.celerix.blog.core.domain.entity.Category;
import com.celerix.blog.core.domain.entity.Tag;
import com.celerix.blog.core.mapper.ArticleMapper;
import com.celerix.blog.core.mapper.CategoryMapper;
import com.celerix.blog.core.mapper.TagMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class SitemapController {

    private final ArticleMapper articleMapper;
    private final CategoryMapper categoryMapper;
    private final TagMapper tagMapper;

    @Value("${xblog.site-url}")
    private String siteUrl;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public String sitemap() {
        StringBuilder xml = new StringBuilder(8192);
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");

        // === 静态页面 ===
        appendUrl(xml, "/home", null, "daily", "1.0");
        appendUrl(xml, "/archives", null, "daily", "0.7");
        appendUrl(xml, "/categories", null, "weekly", "0.7");
        appendUrl(xml, "/tags", null, "weekly", "0.6");
        appendUrl(xml, "/link", null, "weekly", "0.5");

        // === 文章页 (动态) ===
        List<Article> articles = articleMapper.selectList(
                new LambdaQueryWrapper<Article>()
                        .eq(Article::getStatus, "0")
                        .eq(Article::getDelFlag, 0)
                        .orderByDesc(Article::getCreateTime)
        );
        for (Article a : articles) {
            String lastmod = formatDate(a.getUpdateTime() != null ? a.getUpdateTime() : a.getCreateTime());
            appendUrl(xml, "/Article/" + a.getId(), lastmod, "weekly", "0.8");
        }

        // === 分类页 (动态) ===
        List<Category> categories = categoryMapper.selectList(
                new LambdaQueryWrapper<Category>()
                        .eq(Category::getStatus, "0")
                        .eq(Category::getDelFlag, 0)
        );
        for (Category c : categories) {
            String lastmod = formatDate(c.getUpdateTime() != null ? c.getUpdateTime() : c.getCreateTime());
            appendUrl(xml, "/category/" + c.getId(), lastmod, "weekly", "0.6");
        }

        // === 标签页 (动态) ===
        List<Tag> tags = tagMapper.selectList(
                new LambdaQueryWrapper<Tag>()
                        .eq(Tag::getDelFlag, 0)
        );
        for (Tag t : tags) {
            String lastmod = formatDate(t.getUpdateTime() != null ? t.getUpdateTime() : t.getCreateTime());
            appendUrl(xml, "/tag/" + t.getId(), lastmod, "weekly", "0.5");
        }

        xml.append("</urlset>");
        return xml.toString();
    }

    private void appendUrl(StringBuilder xml, String path, String lastmod, String changefreq, String priority) {
        xml.append("  <url>\n");
        xml.append("    <loc>").append(escapeXml(siteUrl)).append(escapeXml(path)).append("</loc>\n");
        if (lastmod != null) {
            xml.append("    <lastmod>").append(lastmod).append("</lastmod>\n");
        }
        xml.append("    <changefreq>").append(changefreq).append("</changefreq>\n");
        xml.append("    <priority>").append(priority).append("</priority>\n");
        xml.append("  </url>\n");
    }

    private static String escapeXml(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&':  sb.append("&amp;"); break;
                case '<':  sb.append("&lt;"); break;
                case '>':  sb.append("&gt;"); break;
                case '"':  sb.append("&quot;"); break;
                case '\'': sb.append("&apos;"); break;
                default:   sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String formatDate(Date date) {
        if (date == null) return null;
        return date.toInstant().atZone(ZoneId.of("Asia/Shanghai")).toLocalDate().format(DATE_FMT);
    }
}
