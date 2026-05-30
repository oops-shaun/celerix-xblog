package com.celerix.blog.core.constants;

public class SystemConstants {
    /**
     * 角色权限：管理员
     */
    public static final String ROLE_ADMIN = "admin";


    /**
     * 文章状态：草稿
     */
    public static final int ARTICLE_STATUS_DRAFT = 1;

    /**
     * 文章状态：正常发布
     */
    public static final int ARTICLE_STATUS_NORMAL = 0;

    /**
     * 评论状态：根评论
     */
    public static final Long COMMENT_IS_ROOT = -1L;
    /**
     * 评论状态：正常
     */
    public static final String COMMENT_STATUS_NORMAL = "0";

    /**
     * 评论状态：审核中
     */
    public static final String COMMENT_STATUS_AUDIT = "2";
    /**
     * 通用状态：正常 (用户、角色、菜单等)
     */
    public static final String STATUS_NORMAL = "0";

    /**
     * 通用状态：删除标记（0，正常，1，逻辑删除）
     */
    public static final int NOT_DELETED = 0;

    /**
     * 通用状态：停用/异常
     */
    public static final String STATUS_DISABLE = "1";

    /**
     * 友链状态：审核通过
     */
    public static final String LINK_STATUS_NORMAL = "0";
    /**
     * 友链状态：待审核
     */
    public static final String LINK_STATUS_WAIT = "2";

    /**
     * 用户类型：管理员
     */
    public static final String USER_TYPE_ADMIN = "0";

    /**
     * 用户类型：普通用户
     */
    public static final String USER_TYPE_USER = "1";

    /**
     * 登录失败最大重试次数
     */
    public static final int MAX_RETRY_COUNT = 5;

    /**
     * 登录失败重试间隔时间（分钟）
     */
    public static final int MAX_RETRY_TIME = 5;

    /**
     * 分类状态：正常
     */
    public static final String CATEGORY_STATUS_NORMAL = "0";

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
     * 登录日志：登录失败标志
     */
    public static final String LOG_LOGOUT_FAIL = "注销异常";
    /**
     * 日志：登录失败标志
     */
    public static final String LOG_FAIL = "1";
    /**
     * 日志：登录成功标志
     */
    public static final String LOG_SUCCESS = "0";
    /**
     * 日志：登录失败
     */
    public static final String LOG_LOGIN_FAIL = "登录失败";
    /**
     * 日志：登录成功
     */
    public static final String LOG_LOGIN_SUCCESS = "登录成功";
    /**
     * Redis Key：后台登录用户
     */
    public static final String REDIS_ADMIN_LOGIN_KEY = "xblog:auth:login_admin:";

    /**
     * Redis Key：前台登录用户
     */
    public static final String REDIS_BLOG_LOGIN_KEY = "xblog:auth:login_user:";
    /**
     * Redis Key：登录失败计数器
     */
    public static final String REDIS_LOGIN_FAIL_KEY = "xblog:auth:login:fail:";

    /**
     * Redis Key：文章浏览量 (Hash结构: xblog:article:viewCount -> {articleId: count})
     */
    public static final String REDIS_ARTICLE_VIEWCOUNT_KEY = "xblog:article:viewCount";

    /**
     * Redis Key：评论点赞数
     */
    public static final String REDIS_COMMENT_LIKE_COUNT_KEY = "xblog:comment:like_count";
    /**
     * Redis Key：用户是否点赞
     */
    public static final String REDIS_COMMENT_USER_LIKE_KEY = "xblog:comment:user_like:";
    /**
     * Redis Key：热点文章列表
     */
    public static final String REDIS_HOT_ARTICLE_LIST_KEY = "xblog:article:hot_list";
    /**
     * Redis Key：点赞持久化的缓冲队列
     */
    public static final String REDIS_LIKE_ASYNC_QUEUE = "xblog:comment:like:queue";

    /**
     * Redis Key：全站统计数据 (Hash结构)
     */
    public static final String REDIS_SITE_STATS_KEY = "xblog:site:stats";

    /**
     * Hash 字段：文章总数
     */
    public static final String STATS_ARTICLE_COUNT = "article_count";

    /**
     * Hash 字段：标签总数
     */
    public static final String STATS_TAG_COUNT = "tag_count";

    /**
     * Hash 字段：分类总数
     */
    public static final String STATS_CATEGORY_COUNT = "category_count";

    /**
     * Redis Key：全站总访问量 (String结构)
     */
    public static final String REDIS_SITE_TOTAL_VIEWS = "xblog:site:total_views";

    /** Redis Key：站点完整配置（JSON 序列化） */
    public static final String REDIS_SITE_CONFIG_KEY = "xblog:site:config";
    /** @deprecated 保留兼容，新代码请使用 REDIS_SITE_CONFIG_KEY */
    @Deprecated
    public static final String REDIS_SITE_NAME_KEY = "site:config:name";

    // 🌟 新增：分类与标签列表缓存 Key
    public static final String REDIS_CATEGORY_LIST_KEY = "xblog:site:category_list";
    public static final String REDIS_TAG_LIST_KEY = "xblog:site:tag_list";
    // 🌟 新增：友链列表缓存 Key
    public static final String REDIS_LINK_LIST_KEY = "xblog:site:link_list";


}