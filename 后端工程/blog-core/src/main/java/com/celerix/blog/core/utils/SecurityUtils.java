package com.celerix.blog.core.utils;

import com.celerix.blog.core.domain.entity.LoginUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class SecurityUtils {

    /**
     * 获取用户
     **/
    public static LoginUser getLoginUser() {
        return (LoginUser) getAuthentication().getPrincipal();
    }

    /**
     * 获取Authentication
     */
    public static Authentication getAuthentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    public static Long getUserId() {
        return getLoginUser().getUser().getId();
    }

    /**
     * 判断当前登录用户是否为超级管理员
     * @return true 是超管
     */
    public static boolean isAdmin() {
        Long id = getUserId();
        // 这里的 1L 需要和你数据库里 admin 用户的 ID 对应
        // 建议使用 SystemConstants.ADMIN_ID
        return id != null && 1L == id;
    }

    /**
     * 判断指定用户ID是否为超级管理员
     * @param userId 用户ID
     * @return true 是超管
     */
    public static boolean isAdmin(Long userId) {
        return userId != null && 1L == userId;
    }

    /**
     * 判断当前用户是否拥有指定权限标识
     */
    public static boolean hasPermission(String permission) {
        LoginUser loginUser = getLoginUser();
        return loginUser.getPermissions() != null && loginUser.getPermissions().contains(permission);
    }

}
