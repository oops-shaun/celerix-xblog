package com.celerix.blog.core.service.impl;

import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.exception.SystemException;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class ImageDomains {
    private static final String LABEL = "[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?";
    private static final Pattern HOST = Pattern.compile("(?=.{1,253}$)(?:" + LABEL + "\\.)+[a-z][a-z0-9-]*[a-z0-9]");
    // 仅处理直接图片地址。跳过围栏、缩进和行内代码，以及 HTML 代码块。
    private static final Pattern IMAGE = Pattern.compile(
            "(?ims)^[ \\t]{0,3}(```+|~~~+)[^\\n]*\\n.*?(?:^[ \\t]*\\1[`~]*[ \\t]*\\r?$|\\z)"
            + "|^(?:    |\\t)[^\\n]*|(`+).*?\\2|<(pre|code)\\b[^>]*>.*?</\\3>"
            + "|(!\\[[^\\]\\n]*\\]\\(\\s*<?|<img\\b[^>]*?\\ssrc\\s*=\\s*['\"]?)(https?://[^/\\s>'\"]+/)");

    private final Pattern origin;
    private final String replacement;

    ImageDomains(String previous, String next) {
        origin = Pattern.compile("(?i)^https?://(?:" + Pattern.quote(previous)
                + "|oss\\.example\\.(?:com|org|net))/");
        replacement = "https://" + next + "/";
    }

    static String host(String input) {
        String value = input == null ? "" : input.trim().toLowerCase(Locale.ROOT)
                .replaceFirst("^https?://", "").replaceFirst("/$", "");
        if (!HOST.matcher(value).matches() || value.length() - value.lastIndexOf('.') > 64) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "请输入有效图片域名，不含端口、路径或参数");
        }
        return value;
    }

    String url(String value) {
        if (value == null) return null;
        if ("http://www.example.org/avatar/default-avatar.jpg".equals(value)) {
            return replacement + "avatar/default-avatar.png";
        }
        return origin.matcher(value).replaceFirst(replacement);
    }

    String content(String text) {
        if (text == null) return null;
        return IMAGE.matcher(text).replaceAll(match -> Matcher.quoteReplacement(
                match.group(4) == null ? match.group() : match.group(4) + url(match.group(5))));
    }
}
