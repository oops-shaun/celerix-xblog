package com.celerix.blog.core.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.elasticsearch.repository.config.EnableElasticsearchRepositories;

@Configuration
@ConditionalOnProperty(name = "xblog.search-enabled", matchIfMissing = true)
@EnableElasticsearchRepositories(basePackages = "com.celerix.blog.core")
public class SearchConfig {
}
