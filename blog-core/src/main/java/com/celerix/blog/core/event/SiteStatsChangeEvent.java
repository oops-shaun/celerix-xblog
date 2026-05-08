package com.celerix.blog.core.event;

import org.springframework.context.ApplicationEvent;

/**
 * 全站统计数据变更事件
 */
public class SiteStatsChangeEvent extends ApplicationEvent {
    private final String statType; // 统计类型，如 SystemConstants.STATS_ARTICLE_COUNT
    private final int delta;       // 变更量：正数为增加，负数为减少

    public SiteStatsChangeEvent(Object source, String statType, int delta) {
        super(source);
        this.statType = statType;
        this.delta = delta;
    }

    public String getStatType() {
        return statType;
    }

    public int getDelta() {
        return delta;
    }
}