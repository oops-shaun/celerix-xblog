package com.celerix.blog.core.service;

import org.springframework.web.multipart.MultipartFile;

public interface OSSUploadService {
    // 更新头像
    String uploadAvatar(MultipartFile avatar);

    String uploadArticleThumbnail(MultipartFile thumbnail, Long articleId);
}
