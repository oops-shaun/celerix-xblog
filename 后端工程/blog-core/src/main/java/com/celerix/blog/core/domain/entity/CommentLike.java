package com.celerix.blog.core.domain.entity;

import java.util.Date;

import java.io.Serializable;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
/**
 * 评论点赞记录表(CommentLike)表实体类
 *
 * @author celerix
 * @since 2025-12-10 09:24:40
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@TableName("blog_comment_like")
@Schema(name = "评论点赞实体表")
public class CommentLike  {
@TableId
    private Long id;

// 评论ID
    private Long commentId;
// 用户ID
    private Long userId;
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

}
