package com.celerix.blog.core.service;

import org.springframework.web.multipart.MultipartFile;

public interface OSSUploadService {
    // 传入目标用户名
    String uploadAvatar(MultipartFile avatar, String userName);
    // 传入文章标题/标识
    String uploadArticleImage(MultipartFile image, String articleIdentifier);
}
