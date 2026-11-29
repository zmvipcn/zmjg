# 🤖 自动化 APK 构建指南

## 快速开始

### 1️⃣ 通过 GitHub 在线构建（无需本地环境）

#### Step A: 手动触发构建

1. 访问仓库页面：https://github.com/zmvipcn/zmjg
2. 点击顶部 **"Actions"** 标签页
3. 左侧选择 **"Build Android APK"**
4. 点击右侧 **"Run workflow"** 按钮
5. 等待 2-5 分钟构建完成

#### Step B: 下载生成的 APK

1. 点击最近的 workflow run 链接
2. 滚动到底部 **"Artifacts"** 区域
3. 点击 **`salary-management-app-debug`** 下载
4. 解压后获得 `app-debug.apk`

---

### 2️⃣ 本地构建（开发调试用）

```bash
# 环境要求：Android Studio + JDK 17
cd android

# Debug 版本（快速测试，可直接安装到真机）
./gradlew assembleDebug

# 生成的 APK 在：
app/build/outputs/apk/debug/app-debug.apk

# 安装到已连接的手机
adb install app/build/outputs/apk/debug/app-debug.apk
```

---

## 🔐 Release 版本签名步骤（上架应用商店必需）

### 生成密钥库（一次性操作）

```bash
keytool -genkey -v \
    -keystore /path/to/my-release-key.keystore \
    -alias salaryAppKey \
    -keyalg RSA \
    -keysize 2048 \
    -validity 10000
```

保存以下信息（非常重要！🔐）：
- **Alias**: `salaryAppKey`
- **Keystore path**: `/path/to/my-release-key.keystore`
- **Key password**: （您设置的密码）
- **Keystore password**: （您设置的密码）

✅ **安全提示**: 将 keystore 文件保存在安全位置，**不要上传到 Git！**

---

### 配置签名参数

编辑 `android/key.properties`（如果不存在就创建）:

```properties
storePassword=myKeystorePassword
keyPassword=myKeyPassword
keyAlias=salaryAppKey
storeFile=/absolute/path/to/my-release-key.keystore
```

修改 `android/app/build.gradle.kts`:

```kotlin
// 找到 android/signingConfigs 区块
val keystorePropertiesFile = rootProject.file("key.properties")
val keystoreProperties = Properties()
if (keystorePropertiesFile.exists()) {
    keystoreProperties.load(keystorePropertiesFile.inputStream())
}

android {
    signingConfigs {
        create("release") {
            storeFile = file(keystoreProperties["storeFile"] as String)
            storePassword = keystoreProperties["storePassword"] as String
            keyAlias = keystoreProperties["keyAlias"] as String
            keyPassword = keystoreProperties["keyPassword"] as String
        }
    }
    
    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release") // ← Add this line
        }
    }
}
```

构建生产版本：

```bash
./gradlew clean assembleRelease
# 输出位置：app/build/outputs/apk/release/app-release-unsigned.apk （未签名）
#                   app/build/outputs/apk/release/app-release.apk     （已签名）
```

---

## 📊 构建产物说明

| 类型 | 文件名 | 用途 | 是否可安装 |
|-----|--------|------|----------|
| Debug | `app-debug.apk` | 开发测试、快速迭代 | ✅ 直接安装到手机测试 |
| Release Unsigned | `app-release-unsigned.apk` | 提交到 Google Play 平台 | ❌ 需要额外签名后才能安装 |
| Release Signed | `app-release.apk` | 分发给用户的正式版本 | ✅ 可用于发布 |

---

## 🚀 常用命令速查

```bash
# Clean + Build
./gradlew clean assembleDebug

# Check dependencies
./gradlew dependencies

# Run lint checks
./gradlew lint

# Print build variants  
./gradlew tasks --all | grep assemble

# View app size report
./gradlew bundleRelease && open app/build/reports/bundle/release/index.html
```

---

## ⚠️ 常见问题

### Q: 编译报错说找不到 Android SDK？  
A: 设置环境变量：
```bash
export ANDROID_HOME=/Users/$USER/Library/Android/sdk  # macOS
export ANDROID_HOME=C\:\\Users\\$USER\\AppData\\Local\\Android\\Sdk  # Windows
```

### Q: Gradle 构建很慢？  
A: 开启 Gradle daemon 和并行构建：
```bash
# In gradle.properties
org.gradle.parallel=true
org.gradle.daemon=true
org.gradle.caching=true
```

### Q: Debug APK 安装后闪退？  
A: 检查：
1. USB 调试模式是否开启
2. Logcat 日志：`adb logcat | grep -i zmjg`
3. AndroidManifest.xml 权限声明是否正确
4. API_BASE_URL 是否指向实际服务器地址

---

## 📱 真机测试建议流程

1. **开启开发者选项**: 设置 → 关于手机 → 连续点击"版本号"7 次
2. **打开 USB 调试**: 设置 → 开发者选项 → USB 调试 ON
3. **连接电脑并授权**: 手机弹出"允许 USB 调试"确认勾选
4. **安装 APK**: 
   ```bash
   adb devices  # Should show your device ID
   adb install app/build/outputs/apk/debug/app-debug.apk
   ```
5. **查看日志**（崩溃时排查问题）:
   ```bash
   adb logcat -c  # Clear buffer first
   adb logcat | grep com.zmjg.wages  # Filter your app logs
   ```

---

**当前分支**: `261128-feat-native-android-app-salary-management`  
**下一步**: Push 代码到 GitHub 后自动触发 Actions 构建
