package com.celerix.blog.core.domain.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
// 1. 关键修复：忽略 Redis 中可能存在的未知字段 (如 "enabled", "accountNonExpired" 等)，防止反序列化报错
@JsonIgnoreProperties(ignoreUnknown = true)
public class LoginUser implements UserDetails {

    private User user; // 组合我们自己的 User 实体

    // 存储权限信息（例如：["system:user:list", "system:role:add"]）
    private List<String> permissions;

    public LoginUser(User user, List<String> permissions) {
        this.user = user;
        this.permissions = permissions;
    }

    /**
     * 【核心修改】
     * 将 permissions 字符串列表转换为 Spring Security 需要的权限对象
     * 注意：这里不进行 Redis 序列化，因为 Redis 只存 permissions 字符串即可
     */
    @JsonIgnore
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        if (permissions != null) {
            // 将 String 类型的权限转为 SimpleGrantedAuthority
            return permissions.stream()
                    .map(SimpleGrantedAuthority::new)
                    .collect(Collectors.toList());
        }
        return null;
    }

    @Override
    public String getPassword() {
        return user.getPassword();
    }

    @Override
    public String getUsername() {
        return user.getUserName();
    }

    // 2. 关键修复：添加 @JsonIgnore，防止这些计算属性被序列化到 Redis 中
    @JsonIgnore
    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @JsonIgnore
    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @JsonIgnore
    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @JsonIgnore
    @Override
    public boolean isEnabled() {
        // 判断 status 字段
        return "0".equals(user.getStatus());
    }
}