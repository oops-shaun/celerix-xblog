package com.celerix.blog.core.service.impl;

import com.celerix.blog.core.config.R2Config;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.exception.SystemException;
import com.celerix.blog.core.service.OSSUploadService;
import com.celerix.blog.core.utils.PathUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

@Service
@Slf4j
@RequiredArgsConstructor
public class OSSUploadServiceImpl implements OSSUploadService {

    // 注入我们刚才写的 R2 配置类和 S3Client
    private final R2Config r2Config;
    private final S3Client s3Client;

    // 允许的图片后缀常量
    private static final List<String> ALLOWED_EXTENSIONS = Arrays.asList(".png", ".jpg", ".jpeg");

    @Override
    public String uploadAvatar(MultipartFile avatar) {
        return executeUpload(avatar, PathUtils::generateAvatarPath);
    }

    @Override
    public String uploadArticleThumbnail(MultipartFile thumbnail) {
        return executeUpload(thumbnail, PathUtils::generateThumbnailPath);
    }

    private String executeUpload(MultipartFile file, Function<String, String> pathStrategy) {
        // 1. 校验文件类型
        String originalFilename = file.getOriginalFilename();
        validateFileType(originalFilename);

        // 2. 利用策略生成路径
        String filePath = pathStrategy.apply(originalFilename);

        // 3. 执行实际上传逻辑
        return doUploadToR2(file, filePath);
    }

    private void validateFileType(String originalFilename) {
        if (originalFilename == null) {
            throw new SystemException(AppHttpCodeEnum.UPLOAD_IMG_FILE_TYPE_ERROR);
        }
        boolean isValid = ALLOWED_EXTENSIONS.stream()
                .anyMatch(ext -> originalFilename.toLowerCase().endsWith(ext));

        if (!isValid) {
            throw new SystemException(AppHttpCodeEnum.UPLOAD_IMG_FILE_TYPE_ERROR);
        }
    }

    /**
     * 替换原有的七牛云逻辑，改为 R2 (S3 API) 上传逻辑
     */
    private String doUploadToR2(MultipartFile file, String key) {
        try (InputStream inputStream = file.getInputStream()) {

            // 构建上传请求
            PutObjectRequest putOb = PutObjectRequest.builder()
                    .bucket(r2Config.getBucket())
                    .key(key)
                    // 必须指定 Content-Type，否则浏览器可能直接下载而不是预览图片
                    .contentType(file.getContentType())
                    .build();

            // 执行上传
            s3Client.putObject(putOb, RequestBody.fromInputStream(inputStream, file.getSize()));

            log.info("R2 OSS Upload Success. Key: {}", key);

            // 拼接自定义域名并返回，确保域名以 / 结尾或 key 不以 / 开头
            String domain = r2Config.getDomain();
            if (!domain.endsWith("/")) {
                domain = domain + "/";
            }
            return domain + key;

        } catch (Exception ex) {
            log.error("R2 OSS Upload Exception", ex);
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "文件上传失败");
        }
    }
}