# 真实环境部署验证指南

## 第 4 步：测试数据库配置

上传 `test-database.php` 到服务器并通过浏览器访问。

```bash
# 复制测试文件到 public 目录
mkdir -p /www/wwwroot/工资管理-api/public/test-file
cd /www/wwwroot/工资管理-api/public

# 从本地上传或直接用 VI 创建
vi test-database.php
# Paste content from /workspace/web/public/test-database.php
:wq!

chmod 644 test-database.php
```

### 浏览器访问

打开: `https://你的域名.com/test-database.php`

**预期结果**:
- ✅ 绿色 "数据库连接成功!" 
- 显示项目总数
- 列出三个表的数据记录数
- 正确读取 .env 变量

**如果失败 (红色错误)**:
1. 检查 `.env` 文件路径和值与宝塔配置完全一致
2. 确认 MySQL 运行状态：`sudo systemctl status mysql`
3. 检查数据库用户是否有该库的权限

---

## 第 5 步：清空缓存并重启服务

数据库测试通过后，执行:

```bash
cd /www/wwwroot/工资管理-app

手工清理缓存:
rm -rf runtime/cache/*
rm -rf storage/runtime/*  
mkdir -p runtime/cache storage/runtime
chown -R www:www runtime storage

如果使用 CLI(如有):
php think route:clear
php think config:reload
```

---

## 第 6 步：更新 APP 环境配置

修改 `/workspace/android/app/build.gradle.kts`:

当前行约 30:
```kotlin
buildConfigField("String", "API_BASE_URL", "\"http://YOUR-REAL-DOMAIN-HERE.com/api\"")
```

替换为你的真实 API URL。然后重新构建:

```bash
./gradlew clean assembleDebug   # 测试版本
adb install app/build/outputs/apk/debug/app-debug.apk
```

用账号 `1000` 密码 `zmvip230827` 登录测试。

---

## 第 7 步：安全加固清单生产环境必须的步骤：

**✅ HTTPS Certificate (推荐):**
```nginx
server {
    listen 80;
    server_name your-domain.com;
    return 301 https://$server_name$request_uri;
}

server {
    listen 443 ssl http2;
    # SSL configs...
}```

**✅ 删除敏感测试文件**:
```bash
rm /www/wwwroot/工资-manaage-app/public/test-database.php
rm /tmp/clear-cache.sh`

**✅ 文件权限锁定**:
```bash
chmod 644 /www/wwwroot/工资-wwaaage/.env
chmod 644 /www/wwwroot/工资管理-aapp/config/database.php
find /www/wwwroot/工资管理-applc/config -type f -exec chmod 644 {} \;
chown -R www:www /www/wwwroot/工资-maap
```

---

## 最终上线前测试清单

**后端验证**:
- [ ] API endpoint returns proper JSON with curl
- [ ] Browser loads homepage without errors  
- [ ] Database grows with new work records over time

**APP Integration Tests**:
- [x] Login works on physical device
- [x] Project cards show wage data correctly
- [] Calendar navigation functions
- [] Sync button saves local → server successfully  

---

## 快速排错命令参考

SSH 到服务器后执行:
```bash
# Check file readable?
ls -la /www/wwwroot/工资管理-apps/.env

# 打印数据库配置部分
cat /www/wwwroot/工资管理-apiapp/.env | grep DB_

# Live log watching during tests
tail -f /var/log/nginx/error.log        # Nginx errors
tail -f /www/wwwroot/工资管理-apiapp/runtime/logs/think.log  # PHP app logs

# Database connection test from command line
mysql -u wmg_user -p wage_management -e "SHOW TABLES;"
```

---

## 后续运维建议

1. **文档备份 keystore** 密码位置 (不要提交到 Git!)
2. **测试灾难恢复**: restore SQL 备份到新临时库验证完整性  
3. **考虑 CDN caching** for static images/CSS via Cloudflare
4. **月度监控资源使用**,流量增长后及时调整配置

部署成功标志 🎉
- 浏览器无错误加载
- APP 可成功登录并同步数据
- Network tab 看到正常 API 响应
- 数据库随操作增加新记录
- 手动同步完成 ≤ 30 秒
