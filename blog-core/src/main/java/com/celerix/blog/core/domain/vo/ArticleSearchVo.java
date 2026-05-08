package com.celerix.blog.core.domain.vo;

import lombok.Data;

@Data
public class ArticleSearchVo {
    private Long id;
    private String title;
    private String summary;
    private Long viewCount;
}
