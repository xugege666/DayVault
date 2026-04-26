# DayVault

[English](README.md) | [简体中文](README.zh-CN.md)

DayVault is a local Android password vault built with Kotlin and Jetpack Compose. It supports local accounts, encrypted text/file/image secrets, encrypted attachments, encrypted cross-device export/import, duplicate merge with old-secret history, remembered login through Android Keystore, and second-confirmation permanent deletion.

## Features

- Local-only vault data.
- AES-256-GCM encryption for saved records and secret files.
- Argon2id-derived keys for account login and export files.
- Text, image, and file secret storage.
- Image preview with zoom and pan.
- Encrypted `.dayvault` export/import.
- Export password hints: exports use an independent export password and can include a hint shown before import.
- Password input policy: English letters, numbers, and visible English symbols only, up to 13 characters.

## Build

Requirements:

- JDK 17
- Android SDK with API 35
- Android Studio or the command line Android SDK tools

PowerShell:

```powershell
$env:JAVA_HOME='C:\path\to\jdk17'
$env:ANDROID_HOME='C:\path\to\Android\Sdk'
$env:ANDROID_SDK_ROOT=$env:ANDROID_HOME
$env:Path="$env:JAVA_HOME\bin;$env:ANDROID_HOME\platform-tools;$env:Path"
.\gradlew.bat :app:assembleDebug
```

Debug APK:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Release APK:

Create a local `keystore.properties` file, which is ignored by Git:

```properties
STORE_FILE=.keys/dayvault-release.jks
STORE_PASSWORD=your-store-password
KEY_ALIAS=dayvault
KEY_PASSWORD=your-key-password
```

Then build:

```powershell
.\gradlew.bat :app:assembleRelease
```

The signed release APK is written to:

```text
app/build/outputs/apk/release/app-release.apk
```

## Tests

```powershell
$env:JAVA_HOME='C:\path\to\jdk17'
$env:ANDROID_HOME='C:\path\to\Android\Sdk'
$env:ANDROID_SDK_ROOT=$env:ANDROID_HOME
$env:Path="$env:JAVA_HOME\bin;$env:ANDROID_HOME\platform-tools;$env:Path"
.\gradlew.bat :app:testDebugUnitTest
```

## Notes

- `local.properties` points to the local SDK and is intentionally ignored.
- A local portable JDK/SDK can be kept under `.tools/`; that directory is ignored by Git.
- Secrets are stored encrypted at rest with AES-256-GCM.
- Account and export keys are derived with Argon2id.
- Export files use the `.dayvault` format. Import requires the export password; the current vault account is used as the merge target.

## License

MIT
