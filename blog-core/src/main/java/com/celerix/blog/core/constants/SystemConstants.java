package com.celerix.blog.core.constants;

public class SystemConstants {

    /**
     * 文章状态：草稿
     */
    public static final int ARTICLE_STATUS_DRAFT = 1;

    /**
     * 文章状态：正常发布
     */
    public static final int ARTICLE_STATUS_NORMAL = 0;

    /**
     * 通用状态：正常 (用户、角色、菜单等)
     */
    public static final String STATUS_NORMAL = "0";

    /**
     * 通用状态：停用/异常
     */
    public static final String STATUS_DISABLE = "1";

    /**
     * 友链状态：审核通过
     */
    public static final String LINK_STATUS_NORMAL = "0";

    /**
     * 用户类型：管理员
     */
    public static final String USER_TYPE_ADMIN = "0";

    /**
     * 用户类型：普通用户
     */
    public static final String USER_TYPE_USER = "1";

    /**
     * 菜单类型：目录
     */
    public static final String MENU_TYPE_DIR = "M";

    /**
     * 菜单类型：菜单
     */
    public static final String MENU_TYPE_MENU = "C";

    /**
     * 菜单类型：按钮
     */
    public static final String MENU_TYPE_BUTTON = "F";

    /**
     * 超级管理员ID
     */
    public static final Long ADMIN_ID = 1L;

    /**
     * 评论类型：文章评论
     */
    public static final String ARTICLE_COMMENT = "0";

    /**
     * 评论类型：友链评论
     */
    public static final String LINK_COMMENT = "1";

    /**
     * Redis Key：后台登录用户
     */
    public static final String REDIS_ADMIN_LOGIN_KEY = "admin_login:";

    /**
     * Redis Key：前台登录用户
     */
    public static final String REDIS_BLOG_LOGIN_KEY = "blog_login:";
}