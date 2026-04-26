# DayVault

[English](README.md) | [简体中文](README.zh-CN.md)

DayVault 是一个本地 Android 密码保险库，使用 Kotlin 和 Jetpack Compose 构建。它支持本地账号、加密文本/文件/图片密码、加密附件、跨设备加密导入导出、重复记录合并、旧密码历史、Android Keystore 记住登录，以及删除账号二次确认。

## 功能

- 数据仅保存在本机。
- 使用 AES-256-GCM 加密记录和密码文件。
- 账号登录密钥和导出文件密钥均使用 Argon2id 派生。
- 支持文本、图片、任意文件作为密码内容。
- 图片预览支持缩放和拖动。
- 支持加密 `.dayvault` 导入导出。
- 导出密码提示词：导出时设置独立导出密码，可额外填写提示词；导入时先显示提示词，再验证导出密码。
- 密码输入规则：仅允许英文、数字和英文符号，最长 13 位。

## 构建

要求：

- JDK 17
- Android SDK API 35
- Android Studio 或命令行 Android SDK 工具

PowerShell：

```powershell
$env:JAVA_HOME='C:\path\to\jdk17'
$env:ANDROID_HOME='C:\path\to\Android\Sdk'
$env:ANDROID_SDK_ROOT=$env:ANDROID_HOME
$env:Path="$env:JAVA_HOME\bin;$env:ANDROID_HOME\platform-tools;$env:Path"
.\gradlew.bat :app:assembleDebug
```

Debug APK：

```text
app/build/outputs/apk/debug/app-debug.apk
```

Release APK：

先创建本机 `keystore.properties` 文件。该文件已被 Git 忽略：

```properties
STORE_FILE=.keys/dayvault-release.jks
STORE_PASSWORD=your-store-password
KEY_ALIAS=dayvault
KEY_PASSWORD=your-key-password
```

然后构建：

```powershell
.\gradlew.bat :app:assembleRelease
```

签名后的发行版 APK 输出位置：

```text
app/build/outputs/apk/release/app-release.apk
```

## 测试

```powershell
$env:JAVA_HOME='C:\path\to\jdk17'
$env:ANDROID_HOME='C:\path\to\Android\Sdk'
$env:ANDROID_SDK_ROOT=$env:ANDROID_HOME
$env:Path="$env:JAVA_HOME\bin;$env:ANDROID_HOME\platform-tools;$env:Path"
.\gradlew.bat :app:testDebugUnitTest
```

## 说明

- `local.properties` 指向本机 Android SDK，已被 Git 忽略。
- 本机便携 JDK/SDK 可放在 `.tools/` 下，该目录已被 Git 忽略。
- 密码数据使用 AES-256-GCM 加密存储。
- 账号密钥和导出密钥使用 Argon2id 派生。
- 导出文件使用 `.dayvault` 格式。导入时只需要导出密码，当前已登录保险库账号会作为合并目标。

## 许可证

MIT
