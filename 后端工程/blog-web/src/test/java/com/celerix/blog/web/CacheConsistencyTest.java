package com.celerix.blog.web;

import com.celerix.blog.core.config.RedisConfig;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.entity.LoginUser;
import com.celerix.blog.core.domain.entity.User;
import com.celerix.blog.core.service.impl.UserSessionServiceImpl;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.serializer.RedisSerializer;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import com.celerix.blog.core.convert.CategoryConverter;
import com.celerix.blog.core.domain.dto.UpdateCategoryDto;
import com.celerix.blog.core.domain.entity.Category;
import com.celerix.blog.core.listener.ArticleEsSyncListener;
import com.celerix.blog.core.mapper.ArticleMapper;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronization;
import com.celerix.blog.core.service.impl.CategoryServiceImpl;
import com.celerix.blog.core.utils.RedisCache;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CacheConsistencyTest {
    @Test
    void disablingCategoryInvalidatesSiteCounts() {
        RedisTemplate redis = mock(RedisTemplate.class);
        CategoryConverter converter = mock(CategoryConverter.class);
        CategoryServiceImpl service = spy(new CategoryServiceImpl(converter, mock(ArticleMapper.class), new RedisCache(redis), null));
        UpdateCategoryDto dto = new UpdateCategoryDto();
        dto.setStatus("1");
        Category category = new Category();
        when(converter.toCategory(dto)).thenReturn(category);
        doReturn(true).when(service).updateById(category);
        assertTrue(service.updateCategory(dto));
        verify(redis).delete(SystemConstants.REDIS_SITE_STATS_KEY);
        verify(redis).delete(SystemConstants.REDIS_CATEGORY_LIST_KEY);
    }

    @Test
    void invalidationOnlyRunsOnCommit() {
        RedisTemplate redis = mock(RedisTemplate.class);
        RedisCache cache = new RedisCache(redis);
        TransactionSynchronizationManager.initSynchronization();
        try {
            cache.invalidateAfterCommit("hot", "links");
            verifyNoInteractions(redis);
            TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
            verify(redis).delete(Arrays.asList("hot", "links"));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void luaArgumentsMatchExistingRedisEncoding() {
        var template = new RedisConfig().redisTemplate(mock(RedisConnectionFactory.class));
        var serializer = (RedisSerializer<Object>) template.getValueSerializer();
        assertEquals("3000000000", new String(serializer.serialize(3000000000L), StandardCharsets.UTF_8));
        assertEquals("\"4:7:1\"", new String(serializer.serialize("4:7:1"), StandardCharsets.UTF_8));
        assertEquals("4:7:1", serializer.deserialize(serializer.serialize("4:7:1")));
    }

    @Test
    @SuppressWarnings("unchecked")
    void profileRefreshDoesNotRecreateExpiredSessions() {
        RedisTemplate redis = mock(RedisTemplate.class);
        ValueOperations values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        String blog = SystemConstants.REDIS_BLOG_LOGIN_KEY + 7;
        String admin = SystemConstants.REDIS_ADMIN_LOGIN_KEY + 7;
        LoginUser session = new LoginUser();
        when(values.get(blog)).thenReturn(session);
        when(values.get(admin)).thenReturn(new LoginUser());
        when(redis.getExpire(blog)).thenReturn(30L);
        when(redis.getExpire(admin)).thenReturn(-2L);
        User user = new User();
        user.setId(7L);
        var service = new UserSessionServiceImpl(new RedisCache(redis));
        TransactionSynchronizationManager.initSynchronization();
        try {
            service.refreshUserSessions(user);
            verifyNoInteractions(values);
            TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
            verify(values).setIfPresent(blog, session, 30L, TimeUnit.SECONDS);
            verify(values, never()).setIfPresent(eq(admin), any(), anyLong(), any(TimeUnit.class));
            assertSame(user, session.getUser());
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void indexingWaitsForCommitAndSupportsExplicitResync() {
        var listener = Arrays.stream(ArticleEsSyncListener.class.getDeclaredMethods())
                .filter(method -> method.getName().equals("handleArticleSyncEvent"))
                .findFirst().orElseThrow().getAnnotation(TransactionalEventListener.class);
        assertNotNull(listener);
        assertEquals(TransactionPhase.AFTER_COMMIT, listener.phase());
        assertTrue(listener.fallbackExecution());
    }
}
