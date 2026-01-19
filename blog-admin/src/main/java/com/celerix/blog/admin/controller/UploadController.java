package com.celerix.blog.admin.controller;

import com.celerix.blog.core.annotation.SystemLog;
import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.service.OSSUploadService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/upload")
public class UploadController {

    private final OSSUploadService ossUploadService;

    @PostMapping("/avatar")
    @SystemLog(businessName = "更新头像")
    public ResponseResult<?> uploadAvatar( @RequestParam("avatar") MultipartFile avatar) {
        return ResponseResult.okResult(ossUploadService.uploadAvatar(avatar));
    }

    @PostMapping("/article/thumbnail")
    @SystemLog(businessName = "上传文章缩略图")
    public ResponseResult<?> uploadArticleThumbnail( @RequestParam("thumbnail") MultipartFile thumbnail, @RequestParam("articleId") Long articleId) {
        return ResponseResult.okResult(ossUploadService.uploadArticleThumbnail(thumbnail, articleId));
    }
}
