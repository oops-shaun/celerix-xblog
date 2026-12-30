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
 * 评论表(Comment)表实体类
 *
 * @author celerix
 * @since 2025-12-03 22:10:55
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("blog_comment")
@Schema(name = "评论实体表")
public class Comment  {
    @TableId
    private Long id;

    // 评论类型（0文章评论，1友链评论）
    private String type;

    // 文章id
    private Long articleId;

    // 根评论id (根评论为-1)
    private Long rootId;

    // 评论内容
    private String content;

    // 点赞数 (新增)
    private Long likeCount;

    // 状态 (0正常, 1审核不通过, 2审核中) (新增)
    private String status;

    // 评论IP (新增)
    private String ip;

    // IP属地 (新增)
    private String address;

    // 所回复的目标用户id
    private Long toCommentUserId;

    // 回复目标评论id
    private Long toCommentId;

    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    private Integer delFlag;



}
