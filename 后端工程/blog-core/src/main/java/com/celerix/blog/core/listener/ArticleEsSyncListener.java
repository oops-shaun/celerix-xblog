package com.celerix.blog.core.listener;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.document.ArticleEsDoc;
import com.celerix.blog.core.document.ArticleEsRepository;
import com.celerix.blog.core.domain.entity.Article;
import com.celerix.blog.core.domain.entity.ArticleTag;
import com.celerix.blog.core.domain.entity.Category;
import com.celerix.blog.core.domain.entity.Tag;
import com.celerix.blog.core.event.ArticleSyncEvent;
import com.celerix.blog.core.mapper.ArticleMapper;
import com.celerix.blog.core.service.ArticleTagService;
import com.celerix.blog.core.service.CategoryService;
import com.celerix.blog.core.service.TagService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
@ConditionalOnProperty(name = "xblog.search-enabled", matchIfMissing = true)
@RequiredArgsConstructor
public class ArticleEsSyncListener {

    private final ArticleEsRepository articleEsRepository;
    private final ArticleMapper articleMapper;
    private final CategoryService categoryService;
    private final ArticleTagService articleTagService;
    private final TagService tagService;

    @Async("taskExecutor")
    @TransactionalEventListener(fallbackExecution = true)
    public void handleArticleSyncEvent(ArticleSyncEvent event) {
        Collection<Long> ids = event.getArticleIds();
        if (CollectionUtils.isEmpty(ids)) {
            return;
        }

        try {
            // ================= 1. 处理批量删除 =================
            if (event.isDelete()) {
                // 【修复 1】：ArticleEsDoc 的 ID 是 Long，直接传入 Collection<Long> 即可
                articleEsRepository.deleteAllById(ids);
                log.info("ES 批量同步删除文章成功, 数量: {}, IDs: {}", ids.size(), ids);
                return;
            }

            // ================= 2. 处理批量新增/更新 =================
            List<Article> articles = articleMapper.selectBatchIds(ids).stream()
                    .filter(article -> String.valueOf(SystemConstants.ARTICLE_STATUS_NORMAL).equals(article.getStatus()))
                    .toList();
            Set<Long> unpublished = new HashSet<>(ids);
            articles.forEach(article -> unpublished.remove(article.getId()));
            if (!unpublished.isEmpty()) {
                articleEsRepository.deleteAllById(unpublished);
            }
            if (CollectionUtils.isEmpty(articles)) {
                return;
            }

            // --- 提取分类名称 (解决 effectively final 问题) ---
            Set<Long> categoryIds = articles.stream()
                    .map(Article::getCategoryId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());

            // 【修复 2】：使用 final 声明，确保只赋值一次
            final Map<Long, String> categoryMap;
            if (!categoryIds.isEmpty()) {
                categoryMap = categoryService.listByIds(categoryIds).stream()
                        .collect(Collectors.toMap(Category::getId, Category::getName));
            } else {
                categoryMap = Collections.emptyMap();
            }

            // --- 提取标签集合 (解决 effectively final 问题) ---
            List<ArticleTag> articleTags = articleTagService.list(
                    new LambdaQueryWrapper<ArticleTag>().in(ArticleTag::getArticleId, ids)
            );

            // 【修复 3】：使用 final 声明，确保只赋值一次
            final Map<Long, List<String>> articleTagsMap;
            if (!CollectionUtils.isEmpty(articleTags)) {
                Set<Long> tagIds = articleTags.stream()
                        .map(ArticleTag::getTagId)
                        .collect(Collectors.toSet());

                Map<Long, String> tagIdNameMap = tagService.listByIds(tagIds).stream()
                        .collect(Collectors.toMap(Tag::getId, Tag::getName));

                articleTagsMap = articleTags.stream()
                        .collect(Collectors.groupingBy(
                                ArticleTag::getArticleId,
                                Collectors.mapping(at -> tagIdNameMap.get(at.getTagId()), Collectors.toList())
                        ));
            } else {
                articleTagsMap = Collections.emptyMap();
            }

            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

            // --- 极速流式组装区 ---
            List<ArticleEsDoc> docs = articles.stream().map(article -> {
                ArticleEsDoc doc = new ArticleEsDoc();
                doc.setId(article.getId());
                doc.setTitle(article.getTitle());
                doc.setSummary(article.getSummary());
                doc.setContent(article.getContent());
                doc.setStatus(article.getStatus());
                doc.setViewCount(article.getViewCount());

                if (article.getCreateTime() != null) {
                    doc.setCreateTime(sdf.format(article.getCreateTime()));
                }

                if (article.getCategoryId() != null) {
                    doc.setCategoryName(categoryMap.get(article.getCategoryId()));
                }

                // 从内存 O(1) 提取标签集合，防止出现 NullPointerException
                doc.setTags(articleTagsMap.getOrDefault(article.getId(), Collections.emptyList()));

                return doc;
            }).collect(Collectors.toList());

            articleEsRepository.saveAll(docs);
            log.info("ES 批量同步保存文章成功, 数量: {}, IDs: {}", docs.size(), ids);

        } catch (Exception e) {
            log.error("ES 同步文章失败", e);
        }
    }
}