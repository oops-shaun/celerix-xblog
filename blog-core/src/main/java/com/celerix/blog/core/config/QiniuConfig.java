package com.celerix.blog.core.config;

import com.qiniu.storage.Configuration;
import com.qiniu.storage.Region;
import com.qiniu.storage.UploadManager;
import com.qiniu.util.Auth;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "oss")
public class QiniuConfig {

    private String accessKey;
    private String secretKey;
    private String bucket;
    private String cdnName; // 注意命名规范，驼峰

    /**
     * 配置 UploadManager (单例)
     */
    @Bean
    public UploadManager uploadManager() {
        // 构造一个带指定 Region 对象的配置类
        Configuration cfg = Configuration.create(Region.autoRegion());
        // 指定分片上传版本
        cfg.resumableUploadAPIVersion = Configuration.ResumableUploadAPIVersion.V2;
        return new UploadManager(cfg);
    }

    /**
     * 配置 Auth (单例)
     */
    @Bean
    public Auth auth() {
        return Auth.create(accessKey, secretKey);
    }
}