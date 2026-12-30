package com.celerix.blog.core.service.impl;

import com.celerix.blog.core.config.R2Config;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.exception.SystemException;
import com.celerix.blog.core.service.SiteConfigService;
import com.celerix.blog.core.service.OSSUploadService;
import com.celerix.blog.core.utils.PathUtils;
import com.celerix.blog.core.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

@Service
@Slf4j
@RequiredArgsConstructor
public class OSSUploadServiceImpl implements OSSUploadService {

    private final R2Config r2Config;
    private final SiteConfigService siteConfigService;
    private final S3Client s3Client;
    // 允许的图片后缀常量
    private static final List<String> ALLOWED_EXTENSIONS = Arrays.asList(".png", ".jpg", ".jpeg");

    @Override
    public String uploadAvatar(MultipartFile avatar, String userName) {
        // 如果没有传用户名，则默认使用当前登录人的用户名
        if (!StringUtils.hasText(userName)) {
            userName = SecurityUtils.getLoginUser().getUser().getUserName();
        }
        // 拼接格式: /{userName}/avatar/{uuid}.jpg
        String directory = userName + "/avatar/";
        return executeUpload(avatar, directory);
    }

    @Override
    public String uploadArticleImage(MultipartFile image, String articleIdentifier) {
        if (!StringUtils.hasText(articleIdentifier)) {
            articleIdentifier = "未命名草稿";
        }
        String directory = "note/" + articleIdentifier + "/";
        return executeUpload(image, directory);
    }

    @Override
    public String uploadSiteLogo(MultipartFile file) {
        return executeUpload(file, "site/");
    }

    @Override
    public String uploadSiteFavicon(MultipartFile file) {
        return executeUpload(file, "site/");
    }

    private String executeUpload(MultipartFile file, String directoryPrefix) {
        // 1. 提取并校验后缀 (原有安全逻辑)
        String extension = extractAndValidateExtension(file.getOriginalFilename());
        // 2. 校验文件真实内容 (防伪造文件头绕过)
        validateImageMagicBytes(file, extension);
        // 3. 生成安全文件名
        String safeFilename = UUID.randomUUID().toString().replace("-", "") + extension;
        // 4. 最终 OSS 的 Key
        String finalFilePath = directoryPrefix + safeFilename;
        // 5. 执行上传
        return doUploadToR2(file, finalFilePath, extension);
    }

    /**
     * 提取文件后缀并进行初步的安全白名单校验
     */
    private String extractAndValidateExtension(String originalFilename) {
        if (originalFilename == null || !originalFilename.contains(".")) {
            throw new SystemException(AppHttpCodeEnum.UPLOAD_IMG_FILE_TYPE_ERROR);
        }
        String extension = originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase();

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new SystemException(AppHttpCodeEnum.UPLOAD_IMG_FILE_TYPE_ERROR);
        }
        return extension;
    }

    /**
     * 魔数 (Magic Bytes) 校验，防止将恶意脚本改后缀名为 .png 绕过检查
     */
    private void validateImageMagicBytes(MultipartFile file, String extension) {
        try (InputStream is = file.getInputStream()) {
            byte[] header = new byte[4];
            int read = is.read(header, 0, 4);
            if (read < 4) {
                throw new SystemException(AppHttpCodeEnum.UPLOAD_IMG_FILE_TYPE_ERROR);
            }

            String hexHeader = bytesToHex(header).toUpperCase();
            // JPEG 以 FFD8FF 开头, PNG 以 89504E47 开头
            boolean matches = ".png".equals(extension)
                    ? hexHeader.equals("89504E47") : hexHeader.startsWith("FFD8FF");
            if (!matches) {
                log.warn("检测到非法的图片文件头上传尝试: {}", hexHeader);
                throw new SystemException(AppHttpCodeEnum.UPLOAD_IMG_FILE_TYPE_ERROR);
            }
        } catch (IOException e) {
            log.error("读取上传文件内容异常", e);
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "文件读取失败");
        }
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    /**
     * 根据安全的后缀名强制推断 Content-Type
     */
    private String getSecureContentType(String extension) {
        if (".png".equals(extension)) {
            return "image/png";
        }
        return "image/jpeg"; // 默认涵盖 .jpg 和 .jpeg
    }

    private String doUploadToR2(MultipartFile file, String key, String extension) {
        String url = siteConfigService.imageUrl(key);
        try (InputStream inputStream = file.getInputStream()) {

            // 核心修复点：丢弃前端传入的 file.getContentType()，强制由后端根据安全后缀推断
            String safeContentType = getSecureContentType(extension);

            PutObjectRequest putOb = PutObjectRequest.builder()
                    .bucket(r2Config.getBucket())
                    .key(key)
                    .contentType(safeContentType)
                    .build();

            s3Client.putObject(putOb, RequestBody.fromInputStream(inputStream, file.getSize()));

            log.info("R2 OSS Upload Success. Key: {}", key);

            return url;
        } catch (Exception ex) {
            log.error("R2 OSS Upload Exception. Key: {}", key, ex);
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "文件上传失败");
        }
    }
}