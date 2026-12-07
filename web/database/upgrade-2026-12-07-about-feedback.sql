-- ============================================================
-- 升级脚本：关于页面 / 帮助与反馈 / APP 版本字段
-- 适用已部署的逐梦记工数据库（MySQL 8）
-- 执行前请先备份数据库
-- ============================================================

SET NAMES utf8mb4;

-- 用户反馈表（可重复执行）
CREATE TABLE IF NOT EXISTS `feedbacks` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '反馈 ID',
  `user_id` INT UNSIGNED NOT NULL COMMENT '提交用户 ID',
  `content` TEXT COMMENT '反馈内容',
  `contact` VARCHAR(100) NOT NULL DEFAULT '' COMMENT '联系方式',
  `platform` VARCHAR(10) NOT NULL DEFAULT 'web' COMMENT '来源：web/android/ios/harmony',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0 待处理 1 已处理',
  `reply` TEXT COMMENT '管理员回复',
  `create_time` DATETIME DEFAULT NULL,
  `update_time` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user` (`user_id`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户反馈表';

-- 如果 app_files 表还没有以下字段（老版本库），请取消注释后执行：
-- ALTER TABLE `app_files`
--   ADD COLUMN `version_code` INT NOT NULL DEFAULT 0 COMMENT '版本码（APP 判断更新）' AFTER `version`,
--   ADD COLUMN `force_update` TINYINT NOT NULL DEFAULT 0 COMMENT '是否强制更新：1 是 0 否' AFTER `update_note`;
