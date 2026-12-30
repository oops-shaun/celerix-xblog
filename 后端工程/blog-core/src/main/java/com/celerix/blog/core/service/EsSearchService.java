package com.celerix.blog.core.service;

import com.celerix.blog.core.domain.vo.ArticleSearchVo;
import com.celerix.blog.core.domain.vo.PageVo;

public interface EsSearchService {
    PageVo<ArticleSearchVo> searchArticle(String keyword, Integer pageNum, Integer pageSize);
}