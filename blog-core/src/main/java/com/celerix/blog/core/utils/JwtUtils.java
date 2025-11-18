package com.celerix.blog.core.utils;
import io.jsonwebtoken.*;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

@Component
public class JwtUtils {

    private static final Logger logger = LoggerFactory.getLogger(JwtUtils.class);
    // 从 application.properties 中读取密钥。为了安全，这个密钥应该足够复杂且只存在于服务器。
    @Value("${jwt.secret}")
    private String jwtSecret;

    // 从 application.properties 中读取过期时间（毫秒）
    @Value("${jwt.expiration-ms}")
    private int jwtExpirationMs;

    private SecretKey getSigningKey() {
        // 使用固定的密钥字符串生成一个安全的 SecretKey
        return Keys.hmacShaKeyFor(jwtSecret.getBytes());
    }

    // 根据认证信息生成 JWT
    public String generateJwtToken(Authentication authentication) {
        UserDetails userPrincipal = (UserDetails) authentication.getPrincipal();

        return Jwts.builder()
                .setSubject((userPrincipal.getUsername())) // 将用户名作为 subject
                .setIssuedAt(new Date()) // 设置签发时间
                .setExpiration(new Date((new Date()).getTime() + jwtExpirationMs)) // 设置过期时间
                .signWith(getSigningKey(), SignatureAlgorithm.HS512) // 使用 HS512 算法和密钥进行签名
                .compact();
    }

    // 从 JWT 中解析出用户名
    public String getUserNameFromJwtToken(String token) {
        return Jwts.parser().setSigningKey(getSigningKey()).build().parseClaimsJws(token).getBody().getSubject();
    }

    // 验证 JWT 的有效性
    public boolean validateJwtToken(String authToken) {
        try {
            Jwts.parser().setSigningKey(getSigningKey()).build().parseClaimsJws(authToken);
            return true;
        } catch (SignatureException e) {
            logger.error("Invalid JWT signature: {}", e.getMessage());
        } catch (MalformedJwtException e) {
            logger.error("Invalid JWT token: {}", e.getMessage());
        } catch (ExpiredJwtException e) {
            logger.error("JWT token is expired: {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            logger.error("JWT token is unsupported: {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            logger.error("JWT claims string is empty: {}", e.getMessage());
        }

        return false;
    }
}
