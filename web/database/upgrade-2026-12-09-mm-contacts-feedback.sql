-- 逐梦记工：手机号/邮箱与用户反馈接入 mm.zmvip.cn 用户中心
-- 增加服务端调用所需的 Origin 安全域名配置，不会覆盖已有值

INSERT INTO `system_configs` (`group`, `name`, `title`, `value`, `type`, `create_time`, `update_time`) VALUES
('mm', 'api_origin', '用户中心安全域名 Origin', 'https://zmjg.zmvip.cn', 'text', NOW(), NOW())
ON DUPLICATE KEY UPDATE `title` = VALUES(`title`), `update_time` = NOW();
