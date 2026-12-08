-- 逐梦记工：登录切换为 mm.zmvip.cn 用户中心
-- 执行前请备份 users 表

ALTER TABLE `users`
  ADD COLUMN `mm_uid` INT UNSIGNED DEFAULT NULL COMMENT 'mm 用户中心 UID' AFTER `id`,
  ADD UNIQUE KEY `uk_mm_uid` (`mm_uid`) USING BTREE;

UPDATE `users` SET `mm_uid` = `id` WHERE `mm_uid` IS NULL;
