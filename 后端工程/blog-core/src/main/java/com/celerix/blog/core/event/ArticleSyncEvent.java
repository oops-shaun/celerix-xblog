package com.celerix.blog.core.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.util.Collection;

@Getter
public class ArticleSyncEvent extends ApplicationEvent {
    // 改为存储 ID 集合
    private final Collection<Long> articleIds;
    private final boolean isDelete;

    public ArticleSyncEvent(Object source, Collection<Long> articleIds, boolean isDelete) {
        super(source);
        this.articleIds = articleIds;
        this.isDelete = isDelete;
    }
}
