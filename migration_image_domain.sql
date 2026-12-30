-- ============================================================
-- 图片域名设置 — 安全增量 SQL（在已有 xblog_db 数据库上执行一次）
-- 作用：为「站点设置 → 一键更新所有图片链接」提供域名持久化字段
-- ============================================================
USE `xblog_db`;

-- ----------------------------
-- 1. 为 site_config 增加图片资源域名字段
--    注意：MySQL 8 不支持 ADD COLUMN IF NOT EXISTS，
--    若已执行过本脚本再次执行会报列已存在，可忽略该错误。
-- ----------------------------
ALTER TABLE `site_config`
  ADD COLUMN `image_domain` varchar(500) DEFAULT NULL COMMENT '图片资源域名' AFTER `extra_social`;

-- ----------------------------
-- 2. 播种历史域名，作为「一键更新」时的旧域名
-- ----------------------------
UPDATE `site_config`
SET `image_domain` = NULLIF(@previous_image_domain, '')
WHERE @previous_image_domain IS NOT NULL AND `id` = 1 AND (`image_domain` IS NULL OR `image_domain` = '');
