package com.celerix.blog.web.job;

import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.entity.Article;
import com.celerix.blog.core.domain.entity.CommentLike;
import com.celerix.blog.core.mapper.ArticleMapper;
import com.celerix.blog.core.mapper.CommentLikeMapper;
import com.celerix.blog.core.utils.RedisCache;
import com.celerix.blog.web.runner.ViewCountRunner;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.ListOperations;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.List;

import static org.mockito.Mockito.*;

@SuppressWarnings("unchecked")
class CounterSyncTest {
    private final RedisTemplate redis = mock(RedisTemplate.class);
    private final RedisCache cache = new RedisCache(redis);
    private final ListOperations queue = mock(ListOperations.class);
    private final CommentLikeMapper likes = mock(CommentLikeMapper.class);
    private final UpdateCommentLikeJob job = new UpdateCommentLikeJob(cache, null, likes);
    private final String key = SystemConstants.REDIS_LIKE_ASYNC_QUEUE;

    @Test
    void restartOnlySeedsMissingFieldsWithoutNarrowing() throws Exception {
        HashOperations hash = mock(HashOperations.class);
        when(redis.opsForHash()).thenReturn(hash);
        ArticleMapper articles = mock(ArticleMapper.class);
        Article article = new Article();
        article.setId(3L);
        article.setViewCount(3000000000L);
        when(articles.selectList(any())).thenReturn(List.of(article));
        new ViewCountRunner(articles, cache).run();
        verify(hash).putIfAbsent(SystemConstants.REDIS_ARTICLE_VIEWCOUNT_KEY, "3", 3000000000L);
        verifyNoMoreInteractions(hash);
    }

    @Test
    void likeThenUnlikeAreProcessedInOrder() {
        when(redis.opsForList()).thenReturn(queue);
        when(queue.index(key, 0)).thenReturn("4:7:1", "4:7:0", null);
        job.syncLikeRelation();
        var order = inOrder(likes, queue);
        order.verify(likes).insert(any(CommentLike.class));
        order.verify(queue).leftPop(key);
        order.verify(likes).delete(any());
        order.verify(queue).leftPop(key);
    }

    @Test
    void databaseFailureLeavesHeadForRetry() {
        when(redis.opsForList()).thenReturn(queue);
        when(queue.index(key, 0)).thenReturn("4:7:1");
        when(likes.insert(any(CommentLike.class))).thenThrow(new DataAccessResourceFailureException("offline"));
        job.syncLikeRelation();
        verify(likes).insert(any(CommentLike.class));
        verify(queue, never()).leftPop(key);
    }
}
