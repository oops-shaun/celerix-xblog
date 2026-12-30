package com.celerix.blog.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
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
@NotBlank(message = "文章id不能为空")
    private Long articleId;
// 标签ID
@NotBlank(message = "标签id不能为空")
    private Long tagId;
// 标签名
@NotBlank(message = "标签名不能为空")
    private String tagName;




}
