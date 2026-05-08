package com.celerix.blog.core.domain.vo;

import lombok.Data;
import java.util.Date;

@Data
public class SiteInfoVo {
    private Long articleCount;   // 文章总数
    private Long tagCount;       // 标签总数
    private Long categoryCount;  // 分类总数
    private Long totalViews;     // 网站总访问量
    private Long runningDays;    // 运行天数
    private Date lastUpdateTime; // 网站最后更新时间
}
