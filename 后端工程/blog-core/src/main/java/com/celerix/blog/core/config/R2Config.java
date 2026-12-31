package com.celerix.blog.core.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

import java.net.URI;
import java.util.List;

@Data
@Configuration
@ConfigurationProperties(prefix = "oss")
public class R2Config {

    private String accessKey;
    private String secretKey;
    private String bucket;
    private String endpoint;
    private String domain;
    private List<String> legacyDomains = List.of();
    private String legacyAvatarUrl;
    private boolean localStorage;

    @Bean
    public S3Client s3Client() {
        AwsBasicCredentials credentials = AwsBasicCredentials.create(accessKey, secretKey);
        return S3Client.builder()
                .credentialsProvider(StaticCredentialsProvider.create(credentials))
                .endpointOverride(URI.create(endpoint))
                .forcePathStyle(localStorage)
                // Cloudflare R2 的 Region 必须设置为 auto
                .region(Region.of("auto"))
                .build();
    }
}