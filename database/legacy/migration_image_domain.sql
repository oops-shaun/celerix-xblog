-- ============================================================
-- 图片域名设置 — 安全增量 SQL（在已有 xblog_db 数据库上执行一次）
-- 作用：为「站点设置 → 一键更新所有图片链接」提供域名持久化字段
-- ============================================================
USE `xblog_db`;
SET NAMES utf8mb4;

-- 站点设置迁移可能已创建此列，重复执行时跳过加列。
SET @image_domain_ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.columns
          WHERE table_schema = DATABASE() AND table_name = 'site_config' AND column_name = 'image_domain'),
  'DO 0',
  'ALTER TABLE `site_config` ADD COLUMN `image_domain` varchar(500) DEFAULT NULL COMMENT ''图片资源域名'' AFTER `extra_social`'
);
PREPARE add_image_domain FROM @image_domain_ddl;
EXECUTE add_image_domain;
DEALLOCATE PREPARE add_image_domain;

-- 如需填入历史域名，先在同一会话设置 @previous_image_domain，例如 'old.example.org'。
UPDATE `site_config`
SET `image_domain` = NULLIF(@previous_image_domain, '')
WHERE @previous_image_domain IS NOT NULL AND `id` = 1 AND (`image_domain` IS NULL OR `image_domain` = '');
