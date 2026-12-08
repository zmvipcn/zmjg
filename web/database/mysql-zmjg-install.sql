-- ============================================================
-- 逐梦记工 ThinkPHP 8 数据库初始化脚本
-- 适用数据库：MySQL 8.4
-- 创建时间：2026-11-27
-- 用法：mysql -u root -p zmjg < mysql-zmjg-install.sql
-- ============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- 表结构 users
-- ----------------------------
DROP TABLE IF EXISTS `users`;
CREATE TABLE `users` (
  `id` INT UNSIGNED NOT NULL COMMENT '本站用户 ID（从 1000 起分配，删除后可复用）',
  `mm_uid` INT UNSIGNED DEFAULT NULL COMMENT 'mm 用户中心 UID',
  `real_name` VARCHAR(50) NOT NULL DEFAULT '' COMMENT '姓名/昵称',
  `role` VARCHAR(10) NOT NULL DEFAULT 'user' COMMENT '角色：super/admin/user',
  `password` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '密码哈希',
  `phone` VARCHAR(30) NOT NULL DEFAULT '' COMMENT '手机号',
  `email` VARCHAR(100) NOT NULL DEFAULT '' COMMENT '邮箱',
  `avatar` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '头像 URL',
  `bio` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '个人简介',
  `signature` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '个性签名',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1 启用 0 停用',
  `last_login_time` DATETIME DEFAULT NULL COMMENT '最后登录时间',
  `last_login_ip` VARCHAR(45) NOT NULL DEFAULT '' COMMENT '最后登录 IP',
  `create_time` DATETIME DEFAULT NULL,
  `update_time` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_mm_uid` (`mm_uid`) USING BTREE,
  KEY `idx_role` (`role`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';

-- ----------------------------
-- 表结构 projects
-- ----------------------------
DROP TABLE IF EXISTS `projects`;
CREATE TABLE `projects` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '项目 ID',
  `user_id` INT UNSIGNED NOT NULL COMMENT '所属用户 ID',
  `name` VARCHAR(100) NOT NULL DEFAULT '' COMMENT '项目名称',
  `description` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '项目说明',
  `start_date` DATE NOT NULL COMMENT '开始日期',
  `end_date` DATE DEFAULT NULL COMMENT '结束日期（NULL 为进行中）',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1 进行中 0 已结束',
  `is_default` TINYINT NOT NULL DEFAULT 0 COMMENT '是否为默认项目',
  `daily_wage` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '日工资',
  `overtime_coefficient` DECIMAL(4,2) NOT NULL DEFAULT 1.50 COMMENT '加班工资系数',
  `create_time` DATETIME DEFAULT NULL,
  `update_time` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_status` (`user_id`, `status`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='项目表';

-- ----------------------------
-- 表结构 work_records
-- ----------------------------
DROP TABLE IF EXISTS `work_records`;
CREATE TABLE `work_records` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '记录 ID',
  `project_id` BIGINT UNSIGNED NOT NULL COMMENT '项目 ID',
  `user_id` INT UNSIGNED NOT NULL COMMENT '用户 ID',
  `record_date` DATE NOT NULL COMMENT '记录日期',
  `work_days` DECIMAL(4,1) NOT NULL DEFAULT 1.0 COMMENT '上班天数（支持 0.5）',
  `overtime_hours` DECIMAL(5,1) NOT NULL DEFAULT 0.0 COMMENT '加班时长（小时）',
  `note` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '备注',
  `create_time` DATETIME DEFAULT NULL,
  `update_time` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_project_date` (`project_id`, `record_date`) USING BTREE,
  KEY `idx_user` (`user_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='工天记录表';

-- ----------------------------
-- 表结构 app_files
-- ----------------------------
DROP TABLE IF EXISTS `app_files`;
CREATE TABLE `app_files` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '安装包 ID',
  `platform` VARCHAR(10) NOT NULL DEFAULT 'android' COMMENT '平台：android/ios/harmony',
  `version` VARCHAR(50) NOT NULL DEFAULT '' COMMENT '版本号',
  `version_code` INT NOT NULL DEFAULT 0 COMMENT '版本码（APP 判断更新）',
  `file_name` VARCHAR(150) NOT NULL DEFAULT '' COMMENT '文件名',
  `file_url` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '下载地址',
  `file_size` VARCHAR(30) NOT NULL DEFAULT '' COMMENT '文件大小',
  `update_note` TEXT COMMENT '更新说明',
  `force_update` TINYINT NOT NULL DEFAULT 0 COMMENT '是否强制更新：1 是 0 否',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1 上架 0 下架',
  `sort` INT NOT NULL DEFAULT 0 COMMENT '排序',
  `create_time` DATETIME DEFAULT NULL,
  `update_time` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_platform` (`platform`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='APP 安装包管理表';

-- ----------------------------
-- 表结构 system_configs
-- ----------------------------
DROP TABLE IF EXISTS `system_configs`;
CREATE TABLE `system_configs` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '配置 ID',
  `group` VARCHAR(30) NOT NULL DEFAULT 'system' COMMENT '分组：system/email/sms',
  `name` VARCHAR(50) NOT NULL COMMENT '配置名',
  `title` VARCHAR(100) NOT NULL DEFAULT '' COMMENT '显示标题',
  `value` TEXT COMMENT '配置值',
  `type` VARCHAR(20) NOT NULL DEFAULT 'text' COMMENT '字段类型：text/number',
  `create_time` DATETIME DEFAULT NULL,
  `update_time` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_group_name` (`group`, `name`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统配置表';

-- ----------------------------
-- 表结构 help_articles
-- ----------------------------
DROP TABLE IF EXISTS `help_articles`;
CREATE TABLE `help_articles` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '帮助文章 ID',
  `title` VARCHAR(150) NOT NULL DEFAULT '' COMMENT '标题',
  `category` VARCHAR(30) NOT NULL DEFAULT 'web' COMMENT '分类：web/android/ios/harmony',
  `content` TEXT COMMENT '内容（HTML）',
  `sort` INT NOT NULL DEFAULT 0 COMMENT '排序',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1 显示 0 隐藏',
  `create_time` DATETIME DEFAULT NULL,
  `update_time` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_category` (`category`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='帮助文章表';

-- ----------------------------
-- 表结构 feedbacks
-- ----------------------------
DROP TABLE IF EXISTS `feedbacks`;
CREATE TABLE `feedbacks` (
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

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================
-- 初始数据
-- ============================================================

-- ----------------------------
-- 超级管理员账号（本站 ID: 1000，绑定 mm UID: 1000）
-- ----------------------------
INSERT INTO `users` (`id`, `mm_uid`, `real_name`, `role`, `password`, `phone`, `email`, `avatar`, `bio`, `signature`, `status`, `last_login_time`, `last_login_ip`, `create_time`, `update_time`)
VALUES 
(1000, 1000, '超级管理员', 'super', '$2y$10$FvrQ7ZX6lr.Lvbim7QMRq.T/2Vje.xb781dQLQ7w6tGwsyyI3Mwh6', '', '', '', '逐梦记工内置管理员', '', 1, NULL, '', NOW(), NOW());

-- ----------------------------
-- 系统配置（网站信息部分）
-- ----------------------------
INSERT INTO `system_configs` (`group`, `name`, `title`, `value`, `type`, `create_time`, `update_time`) VALUES
('system', 'site_name', '网站站名', '逐梦记工', 'text', NOW(), NOW()),
('system', 'site_url', '网站地址', 'https://zmjg.zmvip.cn', 'text', NOW(), NOW()),
('system', 'icp', '备案号', '', 'text', NOW(), NOW()),
('system', 'contact', '联系方式', '', 'text', NOW(), NOW()),
('system', 'copyright', '版权信息', '逐梦记工 版权所有', 'text', NOW(), NOW());

-- ----------------------------
-- 系统配置（用户中心接口）
-- ----------------------------
INSERT INTO `system_configs` (`group`, `name`, `title`, `value`, `type`, `create_time`, `update_time`) VALUES
('mm', 'api_url', '用户中心接口地址', 'https://mm.zmvip.cn/api/open', 'text', NOW(), NOW()),
('mm', 'api_origin', '用户中心安全域名 Origin', 'https://zmjg.zmvip.cn', 'text', NOW(), NOW()),
('mm', 'api_key', '用户中心 API 密钥', '', 'text', NOW(), NOW());

-- ----------------------------
-- 系统配置（邮件/SMS 为空，按需填写）
-- ----------------------------
INSERT INTO `system_configs` (`group`, `name`, `title`, `value`, `type`, `create_time`, `update_time`) VALUES
('email', 'host', 'SMTP 服务器', '', 'text', NOW(), NOW()),
('email', 'port', 'SMTP 端口', '465', 'number', NOW(), NOW()),
('email', 'username', '发件邮箱账号', '', 'text', NOW(), NOW()),
('email', 'password', '发件邮箱授权码', '', 'text', NOW(), NOW()),
('email', 'from_name', '发件人名称', '逐梦记工', 'text', NOW(), NOW()),
('sms', 'provider', '短信服务商', '', 'text', NOW(), NOW()),
('sms', 'access_key', 'AccessKey', '', 'text', NOW(), NOW()),
('sms', 'secret_key', 'SecretKey', '', 'text', NOW(), NOW()),
('sms', 'sign_name', '短信签名', '逐梦记工', 'text', NOW(), NOW());

-- ----------------------------
-- 默认帮助文章
-- ----------------------------
INSERT INTO `help_articles` (`id`, `title`, `category`, `content`, `sort`, `status`, `create_time`, `update_time`) VALUES
(1, '欢迎使用逐梦记工帮助中心', 'web', '<h3>逐梦记工使用帮助</h3><p>1. 用户使用 mm.zmvip.cn 用户中心的账号和密码登录，首次登录会自动创建本站用户。</p><p>2. 在「当前项目」中创建项目，每个用户最多同时存在 3 个进行中的项目。</p><p>3. 进入项目详情页后可以通过日历逐天录入上班记录和加班时数，并设置日工资、加班倍率参数。</p><p>4. 项目结束后点击「结束项目」，该项目将转入「历史项目」列表。</p>', 0, 1, NOW(), NOW());

-- ============================================================
-- 完成提示
-- ============================================================
-- 安装完成！
-- 超级管理员账号：1000（请使用 mm.zmvip.cn 用户中心密码登录）
-- ============================================================
