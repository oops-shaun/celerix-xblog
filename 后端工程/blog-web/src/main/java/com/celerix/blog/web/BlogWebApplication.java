package com.celerix.blog.web;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.elasticsearch.repository.config.EnableElasticsearchRepositories;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.celerix.blog")
@MapperScan("com.celerix.blog.core.mapper")
@EnableAsync
@EnableScheduling // 【新增】开启定时任务
@EnableElasticsearchRepositories(basePackages = "com.celerix.blog.core") // 强制指定 ES 扫描 core 模块下的包
public class BlogWebApplication {
    public static void main(String[] args) {
        SpringApplication.run(BlogWebApplication.class, args);
    }
}