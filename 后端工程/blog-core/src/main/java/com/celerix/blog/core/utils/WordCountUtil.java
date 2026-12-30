package com.celerix.blog.core.utils;

import org.springframework.util.StringUtils;

public class WordCountUtil {

    /**
     * 精准计算 Markdown 纯文本字数 (内存级实时计算)
     */
    public static int computeWordCount(String markdown) {
        if (!StringUtils.hasText(markdown)) {
            return 0;
        }

        String text = markdown;

        // 1. 剔除 Markdown 图片: ![alt](url) -> 连同 alt 一起删掉，解决 OSS 长链接问题
        text = text.replaceAll("!\\[.*?\\]\\(.*?\\)", "");

        // 2. 剔除单独存在的 http/https 链接
        text = text.replaceAll("http[s]?://[a-zA-Z0-9./?=_-]+", "");

        // 3. 剔除 HTML 的 img 标签 (防止直接粘贴带 base64 的图片)
        text = text.replaceAll("(?i)<img[^>]+>", "");

        // 4. 剔除 HTML 注释 text = text.replaceAll("", "");

        // 5. 剔除 Markdown 常用排版符号，但保留有效字符
        text = text.replaceAll("[#>*`\\-|=]+", "");

        // 6. 去除所有的空白字符（空格、换行、制表符等）
        text = text.replaceAll("\\s+", "");

        return text.length();
    }
}