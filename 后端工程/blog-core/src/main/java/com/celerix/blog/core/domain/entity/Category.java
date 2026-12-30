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
 * 文章分类表(Category)表实体类
 *
 * @author celerix
 * @since 2025-11-30 16:24:51
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("blog_category")
@Schema(name = "分类实体表")
public class Category  {
@TableId
    private Long id;

// 分类名
    private String name;
// 父分类ID
    private Long pid;
// 描述
    private String description;
// 状态(0正常, 1禁用)
    private String status;
    @TableField(fill=FieldFill.INSERT)
    private Long createBy;
    @TableField(fill=FieldFill.INSERT)
    private Date createTime;
    @TableField(fill= FieldFill.INSERT_UPDATE)
    private Long updateBy;
    @TableField(fill=FieldFill.INSERT_UPDATE)
    private Date updateTime;

    private Integer delFlag;



}
