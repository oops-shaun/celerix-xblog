package com.celerix.blog.web;

import com.celerix.blog.core.config.R2Config;
import com.celerix.blog.core.domain.entity.SiteConfig;
import com.celerix.blog.core.exception.SystemException;
import com.celerix.blog.core.service.SiteConfigService;
import com.celerix.blog.core.service.impl.OSSUploadServiceImpl;
import com.celerix.blog.core.service.impl.SiteConfigServiceImpl;
import com.celerix.blog.core.mapper.SiteConfigMapper;
import com.celerix.blog.core.utils.SecurityUtils;
import com.celerix.blog.core.utils.RedisCache;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.Map;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.mock.web.MockMultipartFile;
import software.amazon.awssdk.services.s3.S3Client;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ImageConfigTest {
    @Mock R2Config r2;
    @Mock S3Client storage;
    @Mock SiteConfigService settings;
    @InjectMocks OSSUploadServiceImpl uploads;

    @Test
    void uploadUsesSiteHostInsteadOfLegacyHttpAddress() {
        SiteConfig config = new SiteConfig();
        config.setImageDomain("img.example.org");
        when(settings.getSiteConfig()).thenReturn(config);
        when(settings.imageUrl(anyString())).thenCallRealMethod();
        var file = new MockMultipartFile("file", "test.png", "image/png",
                new byte[]{(byte) 0x89, 0x50, 0x4e, 0x47, 13, 10, 26, 10});
        assertTrue(uploads.uploadSiteLogo(file).startsWith("https://img.example.org/site/"));
    }

    @Test
    void onlySuperAdminCanMigrateImages() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        SiteConfigMapper mapper = mock(SiteConfigMapper.class);
        var service = new SiteConfigServiceImpl(mapper, mock(RedisCache.class), jdbc, r2);
        try (var security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::isAdmin).thenReturn(false);
            assertThrows(SystemException.class, () -> service.replaceImageDomain("new.example.org"));
            verifyNoInteractions(mapper, jdbc);
        }
    }

    @Test
    void countsChangedRowsOnceAndSkipsUnchangedContent() {
        var mapper = mock(SiteConfigMapper.class);
        var jdbc = mock(JdbcTemplate.class);
        var redis = mock(RedisCache.class);
        var service = new SiteConfigServiceImpl(mapper, redis, jdbc, r2);
        SiteConfig site = new SiteConfig();
        site.setImageDomain("old.example.org");
        when(mapper.selectById(1L)).thenReturn(site);
        String old = "http://old.example.org/a.jpg";
        String next = "https://new.example.org/a.jpg";
        when(jdbc.queryForList(contains("FROM blog_article"), eq(0L))).thenReturn(List.of(
                Map.of("id", 1L, "content", "![](" + old + ")", "thumbnail", old),
                Map.of("id", 2L, "content", "example " + old)));
        when(jdbc.update(startsWith("UPDATE blog_article"), eq(next), eq("![](" + next + ")"), eq(1L))).thenReturn(1);
        try (var security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::isAdmin).thenReturn(true);
            assertEquals(1, service.replaceImageDomain("new.example.org"));
        }
        verify(jdbc, times(1)).update(anyString(), any(Object[].class));
        verify(redis).invalidateAfterCommit(anyString(), anyString(), anyString());
    }

    @Test
    void mismatchedFileTypeNeverReachesStorage() {
        var file = new MockMultipartFile("file", "test.png", "image/png",
                new byte[]{(byte) 0xff, (byte) 0xd8, (byte) 0xff, (byte) 0xe0});
        assertThrows(SystemException.class, () -> uploads.uploadSiteLogo(file));
        verifyNoInteractions(storage);
    }
}
