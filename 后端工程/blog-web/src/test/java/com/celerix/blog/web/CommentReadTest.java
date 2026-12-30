package com.celerix.blog.web;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.convert.CommentConverter;
import com.celerix.blog.core.domain.entity.Comment;
import com.celerix.blog.core.domain.vo.CommentVo;
import com.celerix.blog.core.service.UserService;
import com.celerix.blog.core.service.impl.CommentServiceImpl;
import com.celerix.blog.core.utils.RedisCache;
import com.celerix.blog.core.utils.SecurityUtils;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CommentReadTest {
    @Test
    @SuppressWarnings("unchecked")
    void bothCommentListsReadCurrentLikesBeforeDatabaseSync() {
        var converter = mock(CommentConverter.class);
        var cache = mock(RedisCache.class);
        var service = spy(new CommentServiceImpl(converter, mock(UserService.class), null, null, cache, null));
        doAnswer(call -> {
            Page<Comment> page = call.getArgument(0);
            page.setRecords(List.of(new Comment()));
            return page;
        }).when(service).page(any(Page.class), any());
        doReturn(2L).when(service).count(any());
        when(converter.toCommentVoList(anyList())).thenAnswer(call -> {
            CommentVo vo = new CommentVo();
            vo.setId(7L);
            vo.setRootId(-1L);
            vo.setCreateBy(4L);
            vo.setLikeCount(0L);
            return List.of(vo);
        });
        String key = SystemConstants.REDIS_COMMENT_USER_LIKE_KEY + 4;
        when(cache.hasKey(key)).thenReturn(true);
        when(cache.isMember(key, 7L)).thenReturn(true);
        when(cache.<Number>getMultiCacheMapValue(SystemConstants.REDIS_COMMENT_LIKE_COUNT_KEY, List.of("7")))
                .thenReturn(List.of(3));
        try (var security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getUserId).thenReturn(4L);
            for (var page : List.of(service.getRootCommentList("0", 1L, 1, 10),
                    service.getChildrenCommentList(1L, 1, 10))) {
                var row = (CommentVo) page.getRows().get(0);
                assertEquals(3L, row.getLikeCount());
                assertTrue(row.getIsLiked());
                assertEquals(2L, row.getChildrenCount());
            }
        }
    }
}
