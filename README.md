# DayVault

DayVault is a local Android password vault. It supports local accounts, encrypted text/file/image secrets, encrypted attachments, encrypted cross-device export/import, duplicate merge with old-secret history, remembered login through Android Keystore, and second-confirmation permanent deletion.

## Build

This workspace includes a local portable JDK and Android SDK under `.tools` for verification on this machine. They are ignored by Git.

PowerShell:

```powershell
$env:JAVA_HOME='E:\DAY\.tools\jdk17\jdk-17.0.18+8'
$env:ANDROID_HOME='E:\DAY\.tools\android-sdk'
$env:ANDROID_SDK_ROOT=$env:ANDROID_HOME
$env:Path="$env:JAVA_HOME\bin;$env:ANDROID_HOME\platform-tools;$env:Path"
.\gradlew.bat :app:assembleDebug
```

Debug APK:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Tests

```powershell
$env:JAVA_HOME='E:\DAY\.tools\jdk17\jdk-17.0.18+8'
$env:ANDROID_HOME='E:\DAY\.tools\android-sdk'
$env:ANDROID_SDK_ROOT=$env:ANDROID_HOME
$env:Path="$env:JAVA_HOME\bin;$env:ANDROID_HOME\platform-tools;$env:Path"
.\gradlew.bat :app:testDebugUnitTest
```

## Notes

- `local.properties` points to the local SDK and is intentionally ignored.
- Secrets are stored encrypted at rest with AES-256-GCM.
- Account/export keys are derived with Argon2id.
- Export files use the `.dayvault` format and require the account name plus login password to import.
