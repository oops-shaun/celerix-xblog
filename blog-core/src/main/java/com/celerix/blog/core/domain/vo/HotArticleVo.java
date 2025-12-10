package com.celerix.blog.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class HotArticleVo {

    private Long id;
    // 标题
    private String title;
    // 浏览量
    private Long viewCount;
    // 创建时间
    private Date createTime;
}