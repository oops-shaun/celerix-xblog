package com.celerix.blog.core.service.impl;

import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.exception.SystemException;
import com.celerix.blog.core.service.OSSUploadService;
import com.celerix.blog.core.utils.PathUtils;
import lombok.Data;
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


@Service
@Data
@EnableConfigurationProperties
@ConfigurationProperties(prefix = "oss")
public class OSSUploadServiceImpl implements OSSUploadService {

    private String accessKey;
    private String secretKey;
    private String bucket;
    private String CDNName;

    @Override
    public String uploadAvatar(MultipartFile avatar) {
        // 判断文件类型和文件大小
        // 获取原始文件名
        String originalFilename = avatar.getOriginalFilename();
        // 对文件类型进行判断
        if (originalFilename != null && !originalFilename.endsWith(".png") && !originalFilename.endsWith(".jpg") && !originalFilename.endsWith(".jpeg")) {
            throw new SystemException(AppHttpCodeEnum.AVATAR_FILE_TYPE_ERROR);
        }
        // 上传到OSS
        String filePath = PathUtils.generateFilePathForAvatar(originalFilename);
        String url = uploadOSS(avatar,filePath);
        return url;
    }

    public String uploadOSS(MultipartFile avatar, String filePath){
//构造一个带指定 Region 对象的配置类
        Configuration cfg = Configuration.create(Region.autoRegion());
        cfg.resumableUploadAPIVersion = Configuration.ResumableUploadAPIVersion.V2;// 指定分片上传版本
//...其他参数参考类注释
        UploadManager uploadManager = new UploadManager(cfg);
//默认不指定key的情况下，以文件内容的hash值作为文件名
        String key = filePath;
        Auth auth = Auth.create(accessKey, secretKey);
        String upToken = auth.uploadToken(bucket);
        try {
            Response response = uploadManager.put(avatar.getInputStream(), key, upToken,null, null);
            //解析上传成功的结果
            DefaultPutRet putRet = new Gson().fromJson(response.bodyString(), DefaultPutRet.class);
            System.out.println(putRet.key);
            System.out.println(putRet.hash);
            return CDNName+key;
        } catch (QiniuException ex) {
            ex.printStackTrace();
            if (ex.response != null) {
                System.err.println(ex.response);
                try {
                    String body = ex.response.toString();
                    System.err.println(body);
                } catch (Exception ignored) {
                }
            }
        } catch (IOException e) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR,e.getMessage());
        }
        // TODO: 上传失败应该使用默认头像
        return "www";
    }
}
