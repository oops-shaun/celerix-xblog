package com.celerix.blog.core.service;

import org.springframework.web.multipart.MultipartFile;

public interface OSSUploadService {
    String uploadAvatar(MultipartFile avatar, String userName);
    String uploadArticleImage(MultipartFile image, String articleIdentifier);
    String uploadSiteLogo(MultipartFile file);
    String uploadSiteFavicon(MultipartFile file);
}
