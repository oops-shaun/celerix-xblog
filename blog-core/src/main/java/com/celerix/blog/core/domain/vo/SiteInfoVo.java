package com.celerix.blog.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SiteInfoVo {
    private Long articleCount;
    private Long categoryCount;
    private Long tagCount;
    private Long totalViews;
    private Long todayViews;    // 新增：今日访问量
    private Long userCount;     // 新增：注册用户数
    private Long runningDays;
    private Date lastUpdateTime;
}
