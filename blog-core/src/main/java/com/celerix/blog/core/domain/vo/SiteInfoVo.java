package com.celerix.blog.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SiteInfoVo {
    private String siteName;    // 新增：站点名称
    private Long articleCount;
    private Long categoryCount;
    private Long tagCount;
    private Long totalViews;
    private Long todayViews;
    private Long userCount;
    private Long runningDays;
    private Date lastUpdateTime;
}
