package com.celerix.blog.core.utils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.UUID;

public class PathUtils {
    /**
     * 获取文件后缀名
     */
    public static String getExtension(String fileName) {
        if (fileName == null || fileName.lastIndexOf(".") == -1) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf("."));
    }

    public static String generateUuidFileName() {
        return UUID.randomUUID().toString().replaceAll("-", "");
    }

    public static String generateCommonPath(String fileName) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd/");
        String datePath = sdf.format(new Date());
        return datePath + generateUuidFileName() + getExtension(fileName);
    }

    public static String generateAvatarPath(String fileName) {
        // 假设 SecurityUtils 能获取当前用户名
        String username = SecurityUtils.getLoginUser().getUsername();
        return "avatar/" + username + "/" + generateUuidFileName() + getExtension(fileName);
    }

    public static String generateThumbnailPath(String fileName) {
        return "thumbnail" + "/" + generateUuidFileName() + getExtension(fileName);
    }
}
