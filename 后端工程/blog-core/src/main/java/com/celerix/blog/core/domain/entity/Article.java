package com.celerix.blog.core.domain.entity;

import java.util.Date;

import java.io.Serializable;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
/**
 * 文章表(Article)表实体类
 *
 * @author celerix
 * @since 2025-11-21 22:15:27
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("blog_article")
@Schema(name = "文章实体表")
public class Article  {
@TableId
    private Long id;

// 文章标题
    private String title;
// 文章内容
    private String content;
// 文章摘要
    private String summary;
// 分类ID
    private Long categoryId;
// 缩略图
    private String thumbnail;
// 是否置顶(0否, 1是)
    private String isTop;
// 状态(0已发布, 1草稿)
    private String status;
// 访问量
    private Long viewCount;
// 是否允许评论(0否, 1是)
    private String isComment;

    @TableField(fill = FieldFill.INSERT)
    private Long createBy;
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;
    @TableField(fill=FieldFill.INSERT_UPDATE)
    private Long updateBy;
    @TableField(fill=FieldFill.INSERT_UPDATE)
    private Date updateTime;

    private Integer delFlag;

}
