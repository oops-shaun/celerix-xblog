package com.celerix.blog.core.listener;

import com.celerix.blog.core.document.ArticleEsDoc;
import com.celerix.blog.core.document.ArticleEsRepository;
import com.celerix.blog.core.domain.entity.Article;
import com.celerix.blog.core.event.ArticleSyncEvent;
import com.celerix.blog.core.mapper.ArticleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class ArticleEsSyncListener {

    private final ArticleEsRepository articleEsRepository;
    private final ArticleMapper articleMapper;

    @Async("taskExecutor") // 指定项目中的线程池进行异步处理，不阻塞主线程
    @EventListener
    public void handleArticleSyncEvent(ArticleSyncEvent event) {
        Collection<Long> ids = event.getArticleIds();

        // 防御性编程：空集合直接返回
        if (CollectionUtils.isEmpty(ids)) {
            return;
        }

        try {
            // ================= 1. 处理批量删除 =================
            if (event.isDelete()) {
                // 企业级做法：调用 deleteAllById，避免循环单次 IO，ES 底层会优化为 Bulk API
                articleEsRepository.deleteAllById(ids);
                log.info("ES 批量同步删除文章成功, 数量: {}, IDs: {}", ids.size(), ids);
                return;
            }

            // ================= 2. 处理批量新增/更新 =================
            // 从 DB 批量查询最新数据，防止并发覆盖
            List<Article> articles = articleMapper.selectBatchIds(ids);

            if (!CollectionUtils.isEmpty(articles)) {
                // 使用 Java 8 Stream 优雅地将 Article 实体转为 ArticleEsDoc 倒排索引文档
                List<ArticleEsDoc> docs = articles.stream().map(article -> {
                    ArticleEsDoc doc = new ArticleEsDoc();
                    doc.setId(article.getId());
                    doc.setTitle(article.getTitle());
                    doc.setSummary(article.getSummary());
                    doc.setContent(article.getContent());
                    doc.setStatus(article.getStatus());
                    doc.setViewCount(article.getViewCount());
                    // 如果未来需要在 ES 中存 categoryName，可以在此补充查询和赋值
                    return doc;
                }).collect(Collectors.toList());

                // 批量保存进 ES (同样底层会走 Bulk API，极大地降低段合并的性能损耗)
                articleEsRepository.saveAll(docs);
                log.info("ES 批量同步保存文章成功, 数量: {}, IDs: {}", docs.size(), ids);
            }
        } catch (Exception e) {
            // 吞掉异常，坚决不让 ES 宕机影响 MySQL 的主业务事务
            // 生产级优化：这里通常会将失败的 IDs 塞入 Redis 死信队列，由定时任务重试补偿
            log.error("ES 批量同步文章发生异常, IDs: {}, error: {}", ids, e.getMessage(), e);
        }
    }
}