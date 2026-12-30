package com.celerix.blog.core.domain.entity;

import com.celerix.blog.core.constants.SystemConstants;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.*;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
// 1. 忽略未知属性：防止因 User 字段变更导致 Redis 反序列化失败
@JsonIgnoreProperties(ignoreUnknown = true)
public class LoginUser implements UserDetails {

    // 建议加上版本号，虽然 JSON 序列化对这个依赖不大，但好习惯
    private static final long serialVersionUID = 1L;

    /**
     * 我们只存这两个核心数据到 Redis
     */
    private User user;
    private Set<String> permissions;

    /**
     * 运行时缓存的权限集合
     * 注意：加了 @JsonIgnore，这个字段不会被存入 Redis
     * 它是 transient 的（逻辑上），每次从 Redis 读出来后，第一次调用 getAuthorities 时会重新计算
     */
    @JsonIgnore
    private List<SimpleGrantedAuthority> authorities;

    public LoginUser(User user, Set<String> permissions) {
        this.user = user;
        this.permissions = permissions;
    }

    public boolean canAccessAdmin() {
        return SystemConstants.ADMIN_ID.equals(user.getId())
                || (permissions != null && permissions.stream().anyMatch(p -> p != null && !p.isBlank()));
    }

    @Override
    @JsonIgnore // 2. 关键：禁止将复杂的 authorities 对象序列化到 Redis
    public Collection<? extends GrantedAuthority> getAuthorities() {
        if (authorities != null) {
            return authorities;
        }
        // 优化 Stream 写法
        authorities = Optional.ofNullable(permissions)
                .stream()
                .flatMap(Collection::stream) // 处理 Set<String>
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toList());
        return authorities;
    }

    @Override
    @JsonIgnore
    public String getPassword() {
        return user.getPassword();
    }

    @Override
    @JsonIgnore
    public String getUsername() {
        return user.getUserName();
    }

    @Override
    @JsonIgnore
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    @JsonIgnore
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    @JsonIgnore
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    @JsonIgnore
    public boolean isEnabled() {
        return SystemConstants.STATUS_NORMAL.equals(user.getStatus());
    }
}