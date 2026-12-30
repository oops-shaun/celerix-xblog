package com.celerix.blog.core.utils;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.lionsoul.ip2region.xdb.Searcher;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;
import org.springframework.util.StringUtils;

import java.io.InputStream;
import java.util.*;

@Slf4j
@Component
public class IpLocationUtils {

    /**
     * IP数据库查询器
     */
    private Searcher searcher;

    /**
     * 初始化 ip2region 离线库
     */
    @PostConstruct
    public void init() {

        try (
                InputStream inputStream =
                        new ClassPathResource("ip2region_v4.xdb")
                                .getInputStream()
        ) {

            byte[] dbBytes = StreamUtils.copyToByteArray(inputStream);

            this.searcher = Searcher.newWithBuffer(dbBytes);

            log.info("Ip2Region 离线库加载成功");

        } catch (Exception e) {

            log.error("Ip2Region 离线库加载失败，IP定位功能不可用", e);
        }
    }

    /**
     * 获取原始地址
     * 格式：
     * 国家|区域|省份|城市|ISP
     */
    public String getLocation(String ip) {

        if (!StringUtils.hasText(ip)) {
            return "未知";
        }

        // IPv4 本机
        if ("127.0.0.1".equals(ip)
                || "localhost".equalsIgnoreCase(ip)) {

            return "内网IP";
        }

        // IPv6 本机
        if ("0:0:0:0:0:0:0:1".equals(ip)
                || "::1".equals(ip)) {

            return "内网IP";
        }

        // IPv6 暂不支持
        if (ip.contains(":")) {

            return "IPv6";
        }

        if (searcher == null) {

            log.warn("Ip2Region Searcher 未初始化");

            return "未知";
        }

        try {

            String region = searcher.search(ip);

            return StringUtils.hasText(region)
                    ? region
                    : "未知";

        } catch (Exception e) {

            log.warn("IP地址解析异常: {}, error: {}", ip, e.getMessage());

            return "未知";
        }
    }

    /**
     * 获取简化后的归属地
     *
     * 示例：
     * 中国 山东省
     * 中国 浙江省 杭州市
     * 美国 California
     * 俄罗斯 Khabarovskiy
     * 内网IP
     * IPv6
     */
    public String getSimpleLocation(String ip) {

        String region = getLocation(ip);

        // 未知
        if (!StringUtils.hasText(region)
                || "未知".equals(region)) {

            return "未知";
        }

        // 内网
        if (region.contains("内网IP")) {

            return "内网IP";
        }

        // IPv6
        if ("IPv6".equals(region)) {

            return "IPv6";
        }

        String[] split = region.split("\\|");

        if (split.length == 0) {

            return "未知";
        }

        // 去重 + 过滤 0
        Set<String> validParts = new LinkedHashSet<>();

        for (String item : split) {

            if (!StringUtils.hasText(item)) {
                continue;
            }

            if ("0".equals(item)) {
                continue;
            }

            if ("内网IP".equals(item)) {
                continue;
            }

            validParts.add(
                    translateRegion(item.trim())
            );
        }

        if (validParts.isEmpty()) {

            return "未知";
        }

        List<String> parts = new ArrayList<>(validParts);

        String country = parts.get(0);

        // 中国 IP
        if ("中国".equals(country)) {

            if (parts.size() >= 3) {

                String province = parts.get(1);
                String city = parts.get(2);

                // 避免：
                // 上海市 上海市
                // 北京市 北京市

                if (province.equals(city)
                        || city.contains(province)) {

                    return province;
                }

                return province + " " + city;
            }

            if (parts.size() >= 2) {

                return parts.get(1);
            }

            return "中国";
        }

        // 海外 IP
        else {

            if (parts.size() >= 2) {

                return country + " " + parts.get(1);
            }

            return country;
        }
    }
    private static final Map<String, String> REGION_TRANSLATIONS = Map.ofEntries(

            Map.entry("Khabarovskiy", "哈巴罗夫斯克边疆区"),
            Map.entry("Moscow", "莫斯科"),
            Map.entry("California", "加利福尼亚州"),
            Map.entry("Tokyo", "东京"),
            Map.entry("Osaka", "大阪"),
            Map.entry("England", "英格兰"),
            Map.entry("London", "伦敦"),
            Map.entry("Singapore", "新加坡"),
            Map.entry("Hong Kong", "香港"),

            // 国家
            Map.entry("Russia", "俄罗斯"),
            Map.entry("United States", "美国"),
            Map.entry("Japan", "日本"),
            Map.entry("United Kingdom", "英国")
    );

    private String translateRegion(String text) {

        if (!StringUtils.hasText(text)) {
            return text;
        }

        return REGION_TRANSLATIONS.getOrDefault(text, text);
    }
}