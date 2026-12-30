package com.celerix.blog.core.domain.vo;

import lombok.Data;

import java.util.List;

@Data
public class ArticleSearchVo {
    private Long id;
    private String title;
    private String summary;
    private Long viewCount;
    // 【新增】返回给前端展示
    private String categoryName;
    private List<String> tags;
}
