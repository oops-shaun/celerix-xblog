package com.celerix.blog.core.service.impl;

import com.celerix.blog.core.config.QiniuConfig;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.exception.SystemException;
import com.celerix.blog.core.service.OSSUploadService;
import com.celerix.blog.core.utils.PathUtils;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import com.google.gson.Gson;
import com.qiniu.common.QiniuException;
import com.qiniu.http.Response;
import com.qiniu.storage.Configuration;
import com.qiniu.storage.Region;
import com.qiniu.storage.UploadManager;
import com.qiniu.storage.model.DefaultPutRet;
import com.qiniu.util.Auth;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

@Service
@Slf4j
@RequiredArgsConstructor
public class OSSUploadServiceImpl implements OSSUploadService {

    private final QiniuConfig qiniuConfig;
    private final UploadManager uploadManager;
    private final Auth auth;

    // 允许的图片后缀常量
    private static final List<String> ALLOWED_EXTENSIONS = Arrays.asList(".png", ".jpg", ".jpeg");

    @Override
    public String uploadAvatar(MultipartFile avatar) {
        // 调用通用模版方法，传入具体的路径生成策略
        return executeUpload(avatar, PathUtils::generateAvatarPath);
    }

    @Override
    public String uploadArticleThumbnail(MultipartFile thumbnail, Long articleId) {
        // 调用通用模版方法，使用 Lambda 适配不同的参数
        return executeUpload(thumbnail, (originalFilename) -> PathUtils.generateThumbnailPath(originalFilename, articleId));
    }

    /**
     * 核心模板方法：封装了 校验 -> 路径生成 -> 上传 -> 异常处理 的全过程
     *
     * @param file         文件
     * @param pathStrategy 路径生成策略 (输入原始文件名，输出OSS路径)
     * @return 最终的 URL
     */
    private String executeUpload(MultipartFile file, Function<String, String> pathStrategy) {
        // 1. 校验文件类型
        String originalFilename = file.getOriginalFilename();
        validateFileType(originalFilename);

        // 2. 利用策略生成路径 (多态的体现)
        String filePath = pathStrategy.apply(originalFilename);

        // 3. 执行实际上传逻辑
        return doUploadToQiniu(file, filePath);
    }

    /**
     * 校验逻辑抽取
     */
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
     * 纯粹的七牛云上传逻辑
     */
    private String doUploadToQiniu(MultipartFile file, String key) {
        String upToken = auth.uploadToken(qiniuConfig.getBucket());
        try (InputStream inputStream = file.getInputStream()) {
            Response response = uploadManager.put(inputStream, key, upToken, null, null);

            // 解析上传成功的结果
            DefaultPutRet putRet = new Gson().fromJson(response.bodyString(), DefaultPutRet.class);
            log.info("OSS Upload Success. Key: {}, Hash: {}", putRet.key, putRet.hash);

            return qiniuConfig.getCdnName() + key;

        } catch (QiniuException ex) {
            log.error("OSS Qiniu Exception", ex);
            Response response = ex.response;
            if (response != null) {
                try {
                    log.error("Qiniu Response: {}", response.bodyString());
                } catch (QiniuException ignored) {}
            }
            // 抛出业务异常，让全局异常处理器捕获
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "文件上传失败");
        } catch (IOException e) {
            log.error("OSS IO Exception", e);
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "文件读取失败");
        }
    }
}
