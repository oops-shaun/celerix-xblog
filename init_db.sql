-- 切换到你的博客数据库 (如果数据库不存在则创建)
CREATE DATABASE IF NOT EXISTS `xblog_db` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE `xblog_db`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- 1. 删除所有旧表 (彻底清空旧环境)
-- ----------------------------
DROP TABLE IF EXISTS `blog_article`;
DROP TABLE IF EXISTS `blog_article_tag`;
DROP TABLE IF EXISTS `blog_category`;
DROP TABLE IF EXISTS `blog_comment`;
DROP TABLE IF EXISTS `blog_comment_like`;
DROP TABLE IF EXISTS `blog_link`;
DROP TABLE IF EXISTS `blog_tag`;
DROP TABLE IF EXISTS `site_config`;
DROP TABLE IF EXISTS `sys_login_log`;
DROP TABLE IF EXISTS `sys_menu`;
DROP TABLE IF EXISTS `sys_oper_log`;
DROP TABLE IF EXISTS `sys_role`;
DROP TABLE IF EXISTS `sys_role_menu`;
DROP TABLE IF EXISTS `sys_user`;
DROP TABLE IF EXISTS `sys_user_role`;

-- ----------------------------
-- 2. 重建所有表 (去除了 AUTO_INCREMENT 的脏数据尾巴)
-- ----------------------------
CREATE TABLE `blog_article`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `title` varchar(256) NOT NULL COMMENT '文章标题',
  `content` longtext NULL COMMENT '文章内容',
  `summary` varchar(1024) NULL DEFAULT NULL COMMENT '文章摘要',
  `category_id` bigint NULL DEFAULT NULL COMMENT '分类ID',
  `thumbnail` varchar(256) NULL DEFAULT NULL COMMENT '缩略图',
  `is_top` char(1) NULL DEFAULT '0' COMMENT '是否置顶(0否, 1是)',
  `status` char(1) NULL DEFAULT '1' COMMENT '状态(0已发布, 1草稿)',
  `view_count` bigint NULL DEFAULT 0 COMMENT '访问量',
  `is_comment` char(1) NULL DEFAULT '1' COMMENT '是否允许评论(0否, 1是)',
  `create_by` bigint NULL DEFAULT NULL,
  `create_time` datetime NULL DEFAULT NULL,
  `update_by` bigint NULL DEFAULT NULL,
  `update_time` datetime NULL DEFAULT NULL,
  `del_flag` int NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  INDEX `idx_category_id`(`category_id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章表';

CREATE TABLE `blog_article_tag`  (
  `article_id` bigint NOT NULL COMMENT '文章ID',
  `tag_id` bigint NOT NULL COMMENT '标签ID',
  PRIMARY KEY (`article_id`, `tag_id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章标签关联表';

CREATE TABLE `blog_category`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(128) NOT NULL COMMENT '分类名',
  `pid` bigint NULL DEFAULT -1 COMMENT '父分类ID',
  `description` varchar(512) NULL DEFAULT NULL COMMENT '描述',
  `status` char(1) NULL DEFAULT '0' COMMENT '状态(0正常, 1禁用)',
  `create_by` bigint NULL DEFAULT NULL,
  `create_time` datetime NULL DEFAULT NULL,
  `update_by` bigint NULL DEFAULT NULL,
  `update_time` datetime NULL DEFAULT NULL,
  `del_flag` int NULL DEFAULT 0,
  PRIMARY KEY (`id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章分类表';

CREATE TABLE `blog_comment`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `type` char(1) NULL DEFAULT '0' COMMENT '评论类型(0文章, 1友链)',
  `article_id` bigint NULL DEFAULT NULL COMMENT '文章ID',
  `root_id` bigint NULL DEFAULT -1 COMMENT '根评论ID',
  `content` varchar(512) NULL DEFAULT NULL COMMENT '评论内容',
  `like_count` bigint NULL DEFAULT 0 COMMENT '点赞数',
  `status` char(1) NULL DEFAULT '0' COMMENT '状态(0正常, 1审核不通过, 2审核中)',
  `ip` varchar(128) NULL DEFAULT NULL COMMENT '评论IP',
  `address` varchar(128) NULL DEFAULT NULL COMMENT 'IP属地',
  `to_comment_user_id` bigint NULL DEFAULT -1 COMMENT '回复目标用户ID',
  `to_comment_id` bigint NULL DEFAULT -1 COMMENT '回复目标评论ID',
  `create_by` bigint NULL DEFAULT NULL COMMENT '评论人ID',
  `create_time` datetime NULL DEFAULT NULL,
  `update_by` bigint NULL DEFAULT NULL,
  `update_time` datetime NULL DEFAULT NULL,
  `del_flag` int NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  INDEX `idx_article_id`(`article_id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '评论表';

CREATE TABLE `blog_comment_like`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `comment_id` bigint NOT NULL COMMENT '评论ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `create_time` datetime NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE INDEX `idx_comment_user`(`comment_id`, `user_id`) COMMENT '唯一索引，防止重复点赞'
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '评论点赞记录表';

CREATE TABLE `blog_link`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(256) NULL DEFAULT NULL COMMENT '网站名称',
  `logo` varchar(256) NULL DEFAULT NULL COMMENT '网站Logo',
  `description` varchar(512) NULL DEFAULT NULL COMMENT '描述',
  `address` varchar(128) NULL DEFAULT NULL COMMENT '网站地址',
  `status` char(1) NULL DEFAULT '2' COMMENT '审核状态(0通过, 1未通过, 2未审核)',
  `create_by` bigint NULL DEFAULT NULL,
  `create_time` datetime NULL DEFAULT NULL,
  `update_by` bigint NULL DEFAULT NULL,
  `update_time` datetime NULL DEFAULT NULL,
  `del_flag` int NULL DEFAULT 0,
  PRIMARY KEY (`id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '友链表';

CREATE TABLE `blog_tag`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(128) NOT NULL COMMENT '标签名',
  `create_by` bigint NULL DEFAULT NULL,
  `create_time` datetime NULL DEFAULT NULL,
  `update_by` bigint NULL DEFAULT NULL,
  `update_time` datetime NULL DEFAULT NULL,
  `del_flag` int NULL DEFAULT 0,
  `remark` varchar(500) NULL DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '标签表';

CREATE TABLE `site_config`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `site_name` varchar(100) DEFAULT '个人博客' COMMENT '站点名称',
  `site_logo` varchar(500) DEFAULT NULL COMMENT '站点Logo URL',
  `site_favicon` varchar(500) DEFAULT NULL COMMENT 'Favicon URL',
  `site_description` varchar(500) DEFAULT NULL COMMENT '站点描述(SEO description)',
  `site_keywords` varchar(500) DEFAULT NULL COMMENT 'SEO关键词(逗号分隔)',
  `author_name` varchar(50) DEFAULT 'Admin' COMMENT '作者名称',
  `author_intro` varchar(1000) DEFAULT NULL COMMENT '作者简介',
  `icp_number` varchar(50) DEFAULT NULL COMMENT 'ICP备案号',
  `footer_text` varchar(500) DEFAULT NULL COMMENT 'Footer版权文字',
  `github_url` varchar(500) DEFAULT NULL COMMENT 'GitHub主页',
  `extra_social` json DEFAULT NULL COMMENT '额外社交链接(JSON)',
  `image_domain` varchar(500) DEFAULT NULL COMMENT '图片资源域名',
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `del_flag` int DEFAULT 0,
  PRIMARY KEY (`id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '站点配置表';

CREATE TABLE `sys_login_log`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '访问ID',
  `user_name` varchar(50) NULL DEFAULT '' COMMENT '用户账号',
  `ipaddr` varchar(128) NULL DEFAULT '' COMMENT '登录IP地址',
  `login_location` varchar(255) NULL DEFAULT '' COMMENT '登录地点',
  `browser` varchar(50) NULL DEFAULT '' COMMENT '浏览器类型',
  `os` varchar(50) NULL DEFAULT '' COMMENT '操作系统',
  `email` varchar(100) NULL DEFAULT '' COMMENT '邮箱',
  `status` char(1) NULL DEFAULT '0' COMMENT '登录状态（0成功 1失败）',
  `msg` varchar(255) NULL DEFAULT '' COMMENT '提示消息',
  `login_time` datetime NULL DEFAULT NULL COMMENT '访问时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '系统登录记录';

CREATE TABLE `sys_menu`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '菜单ID',
  `menu_name` varchar(50) NOT NULL COMMENT '菜单名称',
  `parent_id` bigint NULL DEFAULT 0 COMMENT '父菜单ID',
  `order_num` int NULL DEFAULT 0 COMMENT '显示顺序',
  `path` varchar(200) NULL DEFAULT '' COMMENT '路由地址',
  `component` varchar(255) NULL DEFAULT NULL COMMENT '组件路径',
  `is_frame` int NULL DEFAULT 1 COMMENT '是否外链(0是, 1否)',
  `menu_type` char(1) NULL DEFAULT '' COMMENT '类型(M目录, C菜单, F按钮)',
  `visible` char(1) NULL DEFAULT '0' COMMENT '显示状态(0显示, 1隐藏)',
  `status` char(1) NULL DEFAULT '0' COMMENT '菜单状态(0正常, 1停用)',
  `perms` varchar(100) NULL DEFAULT NULL COMMENT '权限标识(如: system:user:list)',
  `icon` varchar(100) NULL DEFAULT '#' COMMENT '图标',
  `create_by` bigint NULL DEFAULT NULL,
  `create_time` datetime NULL DEFAULT NULL,
  `update_by` bigint NULL DEFAULT NULL,
  `update_time` datetime NULL DEFAULT NULL,
  `del_flag` int NULL DEFAULT 0,
  `remark` varchar(500) NULL DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '菜单权限表';

CREATE TABLE `sys_oper_log`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `title` varchar(50) NULL DEFAULT '' COMMENT '模块标题',
  `business_type` int NULL DEFAULT 0 COMMENT '业务类型(0其它 1新增 2修改 3删除)',
  `method` varchar(100) NULL DEFAULT '' COMMENT '方法名称',
  `request_method` varchar(10) NULL DEFAULT '' COMMENT '请求方式',
  `oper_name` varchar(50) NULL DEFAULT '' COMMENT '操作人员',
  `oper_url` varchar(255) NULL DEFAULT '' COMMENT '请求URL',
  `oper_ip` varchar(128) NULL DEFAULT '' COMMENT '主机地址',
  `oper_location` varchar(255) NULL DEFAULT '' COMMENT '操作地点',
  `oper_param` varchar(2000) NULL DEFAULT '' COMMENT '请求参数',
  `json_result` varchar(2000) NULL DEFAULT '' COMMENT '返回参数',
  `status` int NULL DEFAULT 0 COMMENT '操作状态(0正常 1异常)',
  `error_msg` varchar(2000) NULL DEFAULT '' COMMENT '错误消息',
  `oper_time` datetime NULL DEFAULT NULL COMMENT '操作时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '操作日志记录';

CREATE TABLE `sys_role`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `role_name` varchar(30) NOT NULL COMMENT '角色名称',
  `role_key` varchar(100) NOT NULL COMMENT '权限字符(如: admin, common)',
  `role_sort` int NOT NULL DEFAULT 0 COMMENT '显示顺序',
  `status` char(1) NOT NULL DEFAULT '0' COMMENT '状态(0正常, 1停用)',
  `create_by` bigint NULL DEFAULT NULL,
  `create_time` datetime NULL DEFAULT NULL,
  `update_by` bigint NULL DEFAULT NULL,
  `update_time` datetime NULL DEFAULT NULL,
  `del_flag` int NULL DEFAULT 0,
  `remark` varchar(500) NULL DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '角色表';

CREATE TABLE `sys_role_menu`  (
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `menu_id` bigint NOT NULL COMMENT '菜单ID',
  PRIMARY KEY (`role_id`, `menu_id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '角色和菜单关联表';

CREATE TABLE `sys_user`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_name` varchar(64) NOT NULL DEFAULT '' COMMENT '用户名',
  `nick_name` varchar(64) NOT NULL DEFAULT '' COMMENT '昵称',
  `password` varchar(100) NOT NULL DEFAULT '' COMMENT '密码(加密)',
  `type` char(1) NULL DEFAULT '1' COMMENT '用户类型(0管理员, 1普通用户)',
  `status` char(1) NULL DEFAULT '0' COMMENT '状态(0正常, 1停用)',
  `email` varchar(64) NULL DEFAULT NULL COMMENT '邮箱',
  `phonenumber` varchar(32) NULL DEFAULT NULL COMMENT '手机号',
  `sex` char(1) NULL DEFAULT '2' COMMENT '性别(0男, 1女, 2未知)',
  `avatar` varchar(500) NULL DEFAULT NULL COMMENT '头像地址',
  `login_ip` varchar(128) NULL DEFAULT NULL COMMENT '最后登录IP',
  `login_date` datetime NULL DEFAULT NULL COMMENT '最后登录时间',
  `create_by` bigint NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `del_flag` int NULL DEFAULT 0 COMMENT '逻辑删除(0未删, 1已删)',
  `remark` varchar(500) NULL DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE INDEX \x60uk_username\x60(\x60user_name\x60)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户表';

CREATE TABLE `sys_user_role`  (
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  PRIMARY KEY (`user_id`, `role_id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户和角色关联表';


-- ----------------------------
-- 3. 灌入必不可少的 sys_menu 数据
-- ----------------------------
INSERT INTO `sys_menu` VALUES (1, '系统管理', 0, 1, 'system', NULL, 1, 'M', '0', '0', '', 'SettingsOutline', NULL, '2026-01-12 20:27:10', 1, '2026-05-09 16:36:15', 0, '系统管理目录');
INSERT INTO `sys_menu` VALUES (2, '内容管理', 0, 2, 'content', NULL, 1, 'M', '0', '0', '', 'AlbumsOutline', NULL, '2026-01-12 20:27:10', 1, '2026-05-09 16:38:04', 0, '内容管理目录');
INSERT INTO `sys_menu` VALUES (100, '用户管理', 1, 1, 'user', 'system/user/index', 1, 'C', '0', '0', 'system:user:list', 'PersonOutline', NULL, '2026-01-12 20:27:10', 1, '2026-05-09 16:49:05', 0, '用户管理菜单');
INSERT INTO `sys_menu` VALUES (101, '角色管理', 1, 2, 'role', 'system/role/index', 1, 'C', '0', '0', 'system:role:list', 'PeopleOutline', NULL, '2026-01-12 20:27:10', 1, '2026-05-09 16:49:32', 0, '角色管理菜单');
INSERT INTO `sys_menu` VALUES (102, '菜单管理', 1, 3, 'menu', 'system/menu/index', 1, 'C', '0', '0', 'system:menu:list', 'Menu', NULL, '2026-01-12 20:27:10', 1, '2026-05-09 16:49:52', 0, '菜单管理菜单');
INSERT INTO `sys_menu` VALUES (200, '文章管理', 2, 1, 'article', 'content/article/index', 1, 'C', '0', '0', 'content:article:list', 'DocumentTextOutline', NULL, '2026-01-12 20:27:10', 1, '2026-05-09 16:39:52', 0, '文章管理菜单');
INSERT INTO `sys_menu` VALUES (201, '分类管理', 2, 2, 'category', 'content/category/index', 1, 'C', '0', '0', 'content:category:list', 'FolderOpenOutline', NULL, '2026-01-12 20:27:10', 1, '2026-05-09 16:39:24', 0, '分类管理菜单');
INSERT INTO `sys_menu` VALUES (202, '标签管理', 2, 3, 'tag', 'content/tag/index', 1, 'C', '0', '0', 'content:tag:list', 'BookmarkOutline', NULL, '2026-01-12 20:27:10', 1, '2026-05-09 16:39:03', 0, '标签管理菜单');
INSERT INTO `sys_menu` VALUES (203, '友链管理', 2, 4, 'link', 'content/link/index', 1, 'C', '0', '0', 'content:link:list', 'BodyOutline', NULL, '2026-01-12 20:27:10', 1, '2026-05-09 16:41:19', 0, '友链管理菜单');
INSERT INTO `sys_menu` VALUES (1001, '新增用户', 100, 1, '', NULL, 1, 'F', '0', '0', 'system:user:add', 'AddOutline', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (1002, '修改用户', 100, 2, '', NULL, 1, 'F', '0', '0', 'system:user:edit', 'CreateOutline', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (1003, '删除用户', 100, 3, '', NULL, 1, 'F', '0', '0', 'system:user:remove', 'TrashOutline', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (1004, '查询用户', 100, 4, '', NULL, 1, 'F', '0', '0', 'system:user:query', 'SearchOutline', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (1011, '新增角色', 101, 1, '', NULL, 1, 'F', '0', '0', 'system:role:add', 'AddOutline', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (1012, '修改角色', 101, 2, '', NULL, 1, 'F', '0', '0', 'system:role:edit', 'CreateOutline', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (1013, '删除角色', 101, 3, '', NULL, 1, 'F', '0', '0', 'system:role:remove', 'TrashOutline', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (1014, '查询角色', 101, 4, '', NULL, 1, 'F', '0', '0', 'system:role:query', 'Search', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (1020, '新增菜单', 102, 1, '', NULL, 1, 'F', '0', '0', 'system:menu:add', 'AddOutline', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (1021, '修改菜单', 102, 2, '', NULL, 1, 'F', '0', '0', 'system:menu:edit', 'CreateOutline', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (1022, '删除菜单', 102, 3, '', NULL, 1, 'F', '0', '0', 'system:menu:remove', 'TrashOutline', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (1023, '查询菜单', 102, 4, '', NULL, 1, 'F', '0', '0', 'system:menu:query', 'Search', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (2001, '新增文章', 200, 1, '', NULL, 1, 'F', '0', '0', 'content:article:add', 'AddOutline', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (2002, '修改文章', 200, 2, '', NULL, 1, 'F', '0', '0', 'content:article:edit', 'CreateOutline', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (2003, '删除文章', 200, 3, '', NULL, 1, 'F', '0', '0', 'content:article:remove', 'TrashOutline', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (2004, '查询文章', 200, 4, '', NULL, 1, 'F', '0', '0', 'content:article:query', 'Search', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (2011, '新增分类', 201, 1, '', NULL, 1, 'F', '0', '0', 'content:category:add', 'AddOutline', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (2012, '删除分类', 201, 2, '', NULL, 1, 'F', '0', '0', 'content:category:remove', 'TrashOutline', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (2021, '新增标签', 202, 1, '', NULL, 1, 'F', '0', '0', 'content:tag:add', 'AddOutline', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (2022, '删除标签', 202, 2, '', NULL, 1, 'F', '0', '0', 'content:tag:remove', 'TrashOutline', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (2031, '新增友链', 203, 1, '', NULL, 1, 'F', '0', '0', 'content:link:add', 'AddOutline', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (2032, '删除友链', 203, 2, '', NULL, 1, 'F', '0', '0', 'content:link:remove', 'TrashOutline', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (2034, '写博文', 0, 0, 'write', 'content/article/write/index', 1, 'C', '0', '0', 'content:article:writer', 'Pencil', 1, '2026-01-12 21:44:25', 1, '2026-05-09 16:33:53', 0, NULL);

-- 站点设置菜单
INSERT INTO `sys_menu` VALUES (103, '站点设置', 0, 1, 'settings', 'system/settings/index', 1, 'C', '0', '0', 'system:settings:list', 'SettingsOutline', NULL, '2026-01-12 20:27:10', 1, '2026-05-09 16:49:52', 0, '站点设置菜单');
INSERT INTO `sys_menu` VALUES (1024, '查询站点设置', 103, 1, '', NULL, 1, 'F', '0', '0', 'system:settings:query', 'SearchOutline', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');
INSERT INTO `sys_menu` VALUES (1025, '修改站点设置', 103, 2, '', NULL, 1, 'F', '0', '0', 'system:settings:edit', 'CreateOutline', NULL, '2026-01-12 20:27:10', NULL, NULL, 0, '');

-- 站点默认配置
INSERT INTO `site_config` VALUES (1, '个人博客', NULL, NULL, NULL, NULL, 'Admin', NULL, NULL, NULL, NULL, NULL, NULL, '2026-01-12 20:27:10', NULL, NULL, 0);

SET FOREIGN_KEY_CHECKS = 1;
