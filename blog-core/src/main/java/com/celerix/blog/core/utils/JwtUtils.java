package com.celerix.blog.core.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SecureDigestAlgorithm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.UUID;

/**
 * JWT 工具类 (适配 JJWT 0.12.0+ 版本)
 */
@Component
public class JwtUtils {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration-ms}")
    private long expiration;

    /**
     * 获取加密 Key
     */
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }

    /**
     * 生成 JWT (默认过期时间)
     * @param subject 通常传入 用户ID (userId)
     * @return jwt字符串
     */
    public String createJwt(String subject) {
        return createJwt(subject, null);
    }

    /**
     * 生成 JWT (支持自定义过期时间)
     */
    public String createJwt(String subject, Long ttlMillis) {
        long nowMillis = System.currentTimeMillis();
        Date now = new Date(nowMillis);
        if (ttlMillis == null) {
            ttlMillis = expiration;
        }
        long expMillis = nowMillis + ttlMillis;
        Date expDate = new Date(expMillis);

        return Jwts.builder()
                .id(UUID.randomUUID().toString()) // 0.12+ 写法: setId -> id
                .subject(subject)                 // 0.12+ 写法: setSubject -> subject
                .issuedAt(now)                    // 0.12+ 写法: setIssuedAt -> issuedAt
                // 0.12+ 签名写法: 使用 Jwts.SIG.HS512 指定算法
                .signWith(getSigningKey(), Jwts.SIG.HS512)
                .expiration(expDate)
                .compact();
    }

    /**
     * 解析 JWT
     * @param jwt Token字符串
     * @return Claims 对象
     */
    public Claims parseJwt(String jwt) {
        return Jwts.parser()                    // 0.12+ 变动: parserBuilder -> parser
                .verifyWith(getSigningKey())    // 0.12+ 变动: setSigningKey -> verifyWith
                .build()
                .parseSignedClaims(jwt)         // 0.12+ 变动: parseClaimsJws -> parseSignedClaims
                .getPayload();                  // 0.12+ 变动: getBody -> getPayload
    }

    /**
     * 验证 Token 是否有效
     */
    public boolean validateJwtToken(String authToken) {
        try {
            parseJwt(authToken);
            return true;
        } catch (Exception e) {
            // 这里可以加日志 log.error("Token验证失败: {}", e.getMessage());
        }
        return false;
    }
}