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
    @SystemLog(businessName = "上传头像")
    public ResponseResult<?> uploadAvatar(
            @RequestParam("avatar") MultipartFile avatar,
            @RequestParam(value = "userName", required = false) String userName) {
        return ResponseResult.okResult(ossUploadService.uploadAvatar(avatar, userName));
    }

    // 将文章缩略图和文章插图统一合并为文章图片上传接口
    @PostMapping("/article/image")
    @SystemLog(businessName = "上传文章图片")
    public ResponseResult<?> uploadArticleImage(
            @RequestParam("image") MultipartFile image,
            @RequestParam("title") String title) {
        return ResponseResult.okResult(ossUploadService.uploadArticleImage(image, title));
    }

    @PostMapping("/site-logo")
    @SystemLog(businessName = "上传站点Logo")
    public ResponseResult<?> uploadSiteLogo(@RequestParam("file") MultipartFile file) {
        return ResponseResult.okResult(ossUploadService.uploadSiteLogo(file));
    }

    @PostMapping("/site-favicon")
    @SystemLog(businessName = "上传站点Favicon")
    public ResponseResult<?> uploadSiteFavicon(@RequestParam("file") MultipartFile file) {
        return ResponseResult.okResult(ossUploadService.uploadSiteFavicon(file));
    }
}
