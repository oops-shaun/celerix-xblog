-- ============================================================
-- 站点设置功能 — 安全增量 SQL（不删除现有数据）
-- 仅用于缺少站点设置的旧库。新库使用 database/migration/V001__initial_schema.sql。
-- ============================================================
USE `xblog_db`;
SET NAMES utf8mb4;

-- ----------------------------
-- 1. 创建 site_config 表（如不存在）
-- ----------------------------
CREATE TABLE IF NOT EXISTS `site_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `site_name` varchar(100) DEFAULT '' COMMENT '站点名称',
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='站点配置表';

-- ----------------------------
-- 2. 插入默认站点配置（仅当表为空时）
-- ----------------------------
INSERT INTO `site_config` (id, site_name, author_name, create_time, del_flag)
SELECT 1, '个人博客', 'Admin', NOW(), 0
WHERE NOT EXISTS (SELECT 1 FROM `site_config` WHERE id = 1);

-- ----------------------------
-- 3. 新增站点设置菜单（如不存在）
-- ----------------------------
INSERT INTO `sys_menu` (id, menu_name, parent_id, order_num, path, component, is_frame, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, del_flag, remark)
SELECT 103, '站点设置', 0, 1, 'settings', 'system/settings/index', 1, 'C', '0', '0', 'system:settings:list', 'GridOutline', NULL, NOW(), 1, NOW(), 0, '站点设置菜单'
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE id = 103);

INSERT INTO `sys_menu` (id, menu_name, parent_id, order_num, path, component, is_frame, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, del_flag, remark)
SELECT 1024, '查询站点设置', 103, 1, '', NULL, 1, 'F', '0', '0', 'system:settings:query', 'SearchOutline', NULL, NOW(), NULL, NULL, 0, ''
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE id = 1024);

INSERT INTO `sys_menu` (id, menu_name, parent_id, order_num, path, component, is_frame, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, del_flag, remark)
SELECT 1025, '修改站点设置', 103, 2, '', NULL, 1, 'F', '0', '0', 'system:settings:edit', 'CreateOutline', NULL, NOW(), NULL, NULL, 0, ''
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE id = 1025);

-- ----------------------------
-- 4. 为管理员角色(role_id=1)授予新菜单权限（如不存在）
-- ----------------------------
INSERT INTO `sys_role_menu` (role_id, menu_id)
SELECT 1, 103
WHERE NOT EXISTS (SELECT 1 FROM `sys_role_menu` WHERE role_id = 1 AND menu_id = 103);

INSERT INTO `sys_role_menu` (role_id, menu_id)
SELECT 1, 1024
WHERE NOT EXISTS (SELECT 1 FROM `sys_role_menu` WHERE role_id = 1 AND menu_id = 1024);

INSERT INTO `sys_role_menu` (role_id, menu_id)
SELECT 1, 1025
WHERE NOT EXISTS (SELECT 1 FROM `sys_role_menu` WHERE role_id = 1 AND menu_id = 1025);
