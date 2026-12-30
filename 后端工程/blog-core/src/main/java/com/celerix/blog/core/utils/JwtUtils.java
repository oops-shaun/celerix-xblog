package com.celerix.blog.core.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.UUID;

/**
 * JWT 工具类 (适配 JJWT 0.12.0+ 版本)
 */
@Slf4j
@Component
public class JwtUtils {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration-ms}")
    private long expiration;

    /**
     * 启动时严格校验 Secret 长度
     * HS512 算法要求密钥长度必须 >= 512 bit (即 64 字节)
     */
    @PostConstruct
    public void init() {
        if (secret == null || secret.getBytes().length < 64) {
            log.error("严重安全警告: JWT Secret 长度不足 64 字节！当前配置无法满足 HS512 算法的安全性要求，系统可能在生成 Token 时崩溃。请修改 application.yaml");
            // 生产环境中建议直接抛出异常阻止启动： throw new IllegalArgumentException("JWT Secret too short");
        }
    }

    /**
     * 获取加密 Key
     */
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }

    /**
     * 生成 JWT (默认过期时间)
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
                .id(UUID.randomUUID().toString())
                .subject(subject)
                .issuedAt(now)
                .signWith(getSigningKey(), Jwts.SIG.HS512)
                .expiration(expDate)
                .compact();
    }

    /**
     * 解析 JWT
     */
    public Claims parseJwt(String jwt) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(jwt)
                .getPayload();
    }

    /**
     * 验证 Token 是否有效 (区分异常类型，完善安全审计)
     */
    public boolean validateJwtToken(String authToken) {
        try {
            parseJwt(authToken);
            return true;
        } catch (SignatureException e) {
            log.warn("安全警告 - 发现被篡改的 JWT 签名: {}", e.getMessage());
        } catch (MalformedJwtException e) {
            log.warn("安全警告 - 接收到结构无效的 JWT: {}", e.getMessage());
        } catch (ExpiredJwtException e) {
            // 正常业务现象，使用 debug 或 info 记录即可，避免日志刷屏
            log.debug("业务通知 - JWT Token 已过期: {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            log.warn("安全警告 - 不支持的 JWT 格式: {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            log.warn("安全警告 - JWT 载荷为空: {}", e.getMessage());
        } catch (Exception e) {
            log.error("系统异常 - JWT 验证发生未知错误", e);
        }
        return false;
    }
}