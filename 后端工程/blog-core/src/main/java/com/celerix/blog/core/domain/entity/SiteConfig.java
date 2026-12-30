package com.celerix.blog.core.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("site_config")
public class SiteConfig implements Serializable {

    @TableId
    private Long id;

    private String siteName;
    private String siteLogo;
    private String siteFavicon;
    private String siteDescription;
    private String siteKeywords;
    private String authorName;
    private String authorIntro;
    private String icpNumber;
    private String footerText;
    private String githubUrl;
    private String extraSocial;
    private String imageDomain;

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
