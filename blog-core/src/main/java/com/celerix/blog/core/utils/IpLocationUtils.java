package com.celerix.blog.core.utils;

import lombok.extern.slf4j.Slf4j;
import org.lionsoul.ip2region.xdb.Searcher;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;
import org.springframework.util.StringUtils;

import jakarta.annotation.PostConstruct;
import java.io.InputStream;

@Slf4j
@Component
public class IpLocationUtils {

    private Searcher searcher;

    @PostConstruct
    public void init() {
        try {
            // 1. 从 classpath 读取 xdb 文件
            ClassPathResource resource = new ClassPathResource("ip2region_v4.xdb");
            InputStream inputStream = resource.getInputStream();
            // 2. 加载到内存 (byte[])
            byte[] dbBinStr = StreamUtils.copyToByteArray(inputStream);
            // 3. 创建 Searcher 对象
            this.searcher = Searcher.newWithBuffer(dbBinStr);
            log.info("Ip2Region 离线库加载成功");
        } catch (Exception e) {
            log.error("Ip2Region 离线库加载失败，IP定位功能将不可用", e);
        }
    }

    /**
     * 根据 IP 获取地理位置 (原始格式)
     * @param ip IP地址
     * @return 国家|区域|省份|城市|ISP
     */
    public String getLocation(String ip) {
        if (searcher == null || !StringUtils.hasText(ip)) {
            return "未知";
        }
        if ("127.0.0.1".equals(ip) || "localhost".equals(ip) || "0:0:0:0:0:0:0:1".equals(ip)) {
            return "内网IP";
        }
        try {
            // 查询
            String region = searcher.search(ip);
            return region == null ? "未知" : region;
        } catch (Exception e) {
            log.warn("IP地址解析异常: {}, error: {}", ip, e.getMessage());
            return "未知";
        }
    }

    /**
     * 【优化】获取简化的地址
     * 解析逻辑：如果是内网，直接返回"内网IP"；否则优先返回"省份 城市"
     */
    public String getSimpleLocation(String ip) {
        String region = getLocation(ip);

        // 1. 健壮性检查
        if (!StringUtils.hasText(region) || "未知".equals(region)) {
            return "未知";
        }

        // 2. 【核心优化】清洗内网IP数据
        // Ip2Region 对局域网IP可能会返回 "0|0|0|内网IP|内网IP" 这种格式
        if (region.contains("内网IP")) {
            return "内网IP";
        }

        // 3. 解析标准格式: 国家|区域|省份|城市|ISP
        String[] split = region.split("\\|");
        if (split.length < 5) {
            return region; // 格式异常，返回原值
        }

        String country = split[0];  // 国家 (中国)
        String province = split[2]; // 省份 (浙江省)
        String city = split[3];     // 城市 (杭州市)

        // 国内IP：返回 "省份 城市"
        if ("中国".equals(country)) {
            // 过滤掉 "0" (有些数据没有城市信息)
            if ("0".equals(province)) return country;
            if ("0".equals(city)) return province;
            // 避免 "上海 上海市" 这种重复
            if (province.equals(city) || city.contains(province)) {
                return city;
            }
            return province + " " + city;
        }
        // 国外IP：返回 "国家 区域/省份"
        else {
            if ("0".equals(country)) return "未知";
            if (!"0".equals(province)) {
                return country + " " + province;
            }
            return country;
        }
    }
}