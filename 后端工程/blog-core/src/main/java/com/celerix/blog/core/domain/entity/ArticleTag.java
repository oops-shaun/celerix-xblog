package com.celerix.blog.core.domain.entity;


import java.io.Serializable;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
/**
 * 文章标签关联表(ArticleTag)表实体类
 *
 * @author celerix
 * @since 2026-01-10 11:52:35
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("blog_article_tag")
@Schema(name = "文章标签实体表")
public class ArticleTag  {
// 文章ID

    private Long articleId;
// 标签ID

    private Long tagId;

}
