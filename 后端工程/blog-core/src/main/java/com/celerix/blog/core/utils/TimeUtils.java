package com.celerix.blog.core.utils;

import java.util.Date;

public class TimeUtils {
    // 获取当前的时间戳 (ISO格式)（如果需要格式化为字符串）
    public static String getCurrentTimestamp() {
        return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
    }

    // 获取当前时间（返回 Date 类型，适用于数据库的 Date 类型字段）
    public static Date getCurrentDate() {
        return new Date();  // 返回当前时间的 Date 类型对象
    }
}
