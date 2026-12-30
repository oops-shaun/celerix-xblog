package com.celerix.blog.core.service.impl;

import co.elastic.clients.elasticsearch._types.query_dsl.TextQueryType;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.vo.ArticleSearchVo;
import com.celerix.blog.core.domain.vo.PageVo;
import com.celerix.blog.core.document.ArticleEsDoc;
import com.celerix.blog.core.service.EsSearchService;
import com.celerix.blog.core.utils.RedisCache;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.exception.SystemException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.HighlightQuery;
import org.springframework.data.elasticsearch.core.query.highlight.Highlight;
import org.springframework.data.elasticsearch.core.query.highlight.HighlightField;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class EsSearchServiceImpl implements EsSearchService {

    private final ElasticsearchOperations elasticsearchOperations;
    private final RedisCache redisCache;

    @Value("${xblog.search-enabled:true}")
    private boolean searchEnabled;

    @Override
    public PageVo<ArticleSearchVo> searchArticle(String keyword, Integer pageNum, Integer pageSize) {
        if (!StringUtils.hasText(keyword)) {
            return new PageVo<>(new ArrayList<>(), 0L);
        }

        if (!searchEnabled) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "轻量环境未启用搜索，请启动完整环境");
        }

        // 1. 设置高亮字段与规则
        HighlightField titleField = new HighlightField("title");
        HighlightField summaryField = new HighlightField("summary");
        Highlight highlight = new Highlight(List.of(titleField, summaryField));
        HighlightQuery highlightQuery = new HighlightQuery(highlight, ArticleEsDoc.class);

        // 2. 构建原生 NativeQuery (匹配状态为正常，且 title/summary/content 包含关键词)
        NativeQuery query = NativeQuery.builder()
                .withQuery(q -> q
                        .bool(b -> b
                                .filter(f -> f.term(t -> t.field("status").value(SystemConstants.ARTICLE_STATUS_NORMAL)))
                                .must(m -> m
                                        .multiMatch(mm -> mm
                                                .fields("title^5", "tags^3", "categoryName^2", "summary^2", "content")
                                                .query(keyword)
                                                .type(TextQueryType.PhrasePrefix)
                                        )
                                )
                        )
                )
                .withHighlightQuery(highlightQuery)
                .withPageable(PageRequest.of(Math.max(pageNum - 1, 0), pageSize))
                .build();

        // 3. 执行查询
        SearchHits<ArticleEsDoc> searchHits = elasticsearchOperations.search(query, ArticleEsDoc.class);

        // 4. 解析结果并替换高亮文本
        List<ArticleSearchVo> resultList = new ArrayList<>();
        for (SearchHit<ArticleEsDoc> hit : searchHits) {
            ArticleEsDoc doc = hit.getContent();
            ArticleSearchVo vo = new ArticleSearchVo();
            vo.setId(doc.getId());
            vo.setViewCount(doc.getViewCount());
            // 【新增解析】
            vo.setCategoryName(doc.getCategoryName());
            vo.setTags(doc.getTags());

            List<String> hlTitles = hit.getHighlightField("title");
            vo.setTitle(hlTitles.isEmpty() ? doc.getTitle() : hlTitles.get(0));

            List<String> hlSummaries = hit.getHighlightField("summary");
            vo.setSummary(hlSummaries.isEmpty() ? doc.getSummary() : hlSummaries.get(0));

            resultList.add(vo);
        }

        if (!resultList.isEmpty()) {
            List<String> ids = resultList.stream().map(vo -> vo.getId().toString()).toList();
            List<Number> counts = redisCache.getMultiCacheMapValue(SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY, ids);
            for (int i = 0; i < counts.size(); i++) {
                if (counts.get(i) != null) {
                    resultList.get(i).setViewCount(counts.get(i).longValue());
                }
            }
        }
        return new PageVo<>(resultList, searchHits.getTotalHits());
    }
}
