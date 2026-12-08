-- 用户中心（mm.zmvip.cn）接口配置
-- 不会覆盖已经存在的配置值

INSERT INTO `system_configs` (`group`, `name`, `title`, `value`, `type`, `create_time`, `update_time`) VALUES
('mm', 'api_url', '用户中心接口地址', 'https://mm.zmvip.cn/api/open', 'text', NOW(), NOW()),
('mm', 'api_key', '用户中心 API 密钥', '', 'text', NOW(), NOW())
ON DUPLICATE KEY UPDATE `title` = VALUES(`title`), `update_time` = NOW();
