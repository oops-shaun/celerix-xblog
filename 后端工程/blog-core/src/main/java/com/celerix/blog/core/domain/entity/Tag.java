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
 * 标签表(Tag)表实体类
 *
 * @author celerix
 * @since 2026-01-10 11:28:26
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("blog_tag")
@Schema(name = "标签实体表")
public class Tag  {
@TableId
    private Long id;

// 标签名
    private String name;

    @TableField(fill= FieldFill.INSERT)
    private Long createBy;
    @TableField(fill= FieldFill.INSERT)
    private Date createTime;
    @TableField(fill= FieldFill.INSERT_UPDATE)
    private Long updateBy;
    @TableField(fill= FieldFill.INSERT_UPDATE)
    private Date updateTime;

    private Integer delFlag;

    private String remark;



}
