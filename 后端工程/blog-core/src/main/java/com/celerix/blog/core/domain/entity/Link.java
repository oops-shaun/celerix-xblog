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
 * 友链表(Link)表实体类
 *
 * @author celerix
 * @since 2025-12-22 22:53:39
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("blog_link")
@Schema(name = "友链实体表")
public class Link  {
@TableId
    private Long id;

// 网站名称
    private String name;
// 网站Logo
    private String logo;
// 描述
    private String description;
// 网站地址
    private String address;
// 审核状态(0通过, 1未通过, 2未审核)
    private String status;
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
