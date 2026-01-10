package com.celerix.blog.core.domain.dto;

import lombok.Data;

/**
 * 文章标签名数据传输类
 *
 * @author celerix
 * @since 2026-01-10 11:52:35
 */

@Data
public class ArticleTagDto {
// 文章ID
    private Long articleId;
// 标签ID
    private Long tagId;
// 标签名
    private String tagName;




}
