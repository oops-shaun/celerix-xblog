package com.celerix.blog.core.document;

import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

public interface ArticleEsRepository extends ElasticsearchRepository<ArticleEsDoc, Long> {
}
