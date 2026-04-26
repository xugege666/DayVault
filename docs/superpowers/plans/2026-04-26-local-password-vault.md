# Local Password Vault Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a local Android password vault with encrypted records, file/image secrets, encrypted cross-device import/export, remembered login, account switching, direct image display, merge history, and confirmed deletion.

**Architecture:** Use a native Kotlin Android app with focused modules. Crypto and merge logic are pure Kotlin and covered by unit tests. Room persists encrypted metadata while encrypted blobs are stored under app-private storage.

**Tech Stack:** Kotlin, Jetpack Compose, Room, DataStore, Android Keystore, AES-256-GCM, Argon2id through Bouncy Castle.

---

## File Structure

- `settings.gradle.kts`: Gradle plugin management and project registration.
- `build.gradle.kts`: Root Gradle plugin versions.
- `app/build.gradle.kts`: Android app dependencies and build settings.
- `app/src/main/AndroidManifest.xml`: App manifest.
- `app/src/main/java/com/dayvault/MainActivity.kt`: Compose entry point.
- `app/src/main/java/com/dayvault/DayVaultApp.kt`: Root Compose app and screen routing.
- `app/src/main/java/com/dayvault/crypto/CryptoEngine.kt`: Argon2id and AES-GCM helpers.
- `app/src/main/java/com/dayvault/crypto/KeyMaterial.kt`: Key derivation result types.
- `app/src/main/java/com/dayvault/crypto/KeystoreRememberedLogin.kt`: Android Keystore wrapping for remembered login.
- `app/src/main/java/com/dayvault/data/VaultDatabase.kt`: Room database.
- `app/src/main/java/com/dayvault/data/VaultEntities.kt`: Room entities.
- `app/src/main/java/com/dayvault/data/VaultDao.kt`: Room DAO.
- `app/src/main/java/com/dayvault/domain/VaultModels.kt`: Domain models.
- `app/src/main/java/com/dayvault/domain/MergeEngine.kt`: Import merge rules and old secret history creation.
- `app/src/main/java/com/dayvault/repository/VaultRepository.kt`: Account, record, file, export/import orchestration.
- `app/src/main/java/com/dayvault/ui/LoginScreens.kt`: Register/login UI.
- `app/src/main/java/com/dayvault/ui/VaultScreens.kt`: List/detail/settings UI.
- `app/src/main/java/com/dayvault/ui/theme/Theme.kt`: Compose theme.
- `app/src/test/java/com/dayvault/crypto/CryptoEngineTest.kt`: Crypto unit tests.
- `app/src/test/java/com/dayvault/domain/MergeEngineTest.kt`: Merge unit tests.

## Tasks

### Task 1: Scaffold Android Project

**Files:**
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts`
- Create: `app/build.gradle.kts`
- Create: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/java/com/dayvault/MainActivity.kt`
- Create: `app/src/main/java/com/dayvault/DayVaultApp.kt`
- Create: `app/src/main/java/com/dayvault/ui/theme/Theme.kt`

- [ ] **Step 1: Create Gradle and Android app scaffold**

Create Kotlin DSL Gradle files with Android application, Kotlin Android, Compose, Room, DataStore, Bouncy Castle, and JUnit dependencies.

- [ ] **Step 2: Create minimal Compose entry**

Create `MainActivity` and `DayVaultApp` with a placeholder login screen so Android Studio can launch the app.

- [ ] **Step 3: Run build**

Run: `.\gradlew.bat :app:assembleDebug`
Expected: Android build succeeds when JDK 17 and Android SDK are installed.

### Task 2: Crypto Core

**Files:**
- Create: `app/src/main/java/com/dayvault/crypto/KeyMaterial.kt`
- Create: `app/src/main/java/com/dayvault/crypto/CryptoEngine.kt`
- Create: `app/src/test/java/com/dayvault/crypto/CryptoEngineTest.kt`

- [ ] **Step 1: Write failing crypto tests**

Tests cover AES-GCM round trip, tamper rejection, Argon2id deterministic derivation for same password/salt, and different keys for different salts.

- [ ] **Step 2: Run tests to verify failure**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests com.dayvault.crypto.CryptoEngineTest`
Expected: tests fail because `CryptoEngine` is not implemented.

- [ ] **Step 3: Implement crypto helpers**

Implement secure random bytes, Argon2id key derivation, AES-256-GCM encryption and decryption, and constant-time byte comparison.

- [ ] **Step 4: Run tests to verify pass**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests com.dayvault.crypto.CryptoEngineTest`
Expected: all crypto tests pass.

### Task 3: Domain Models and Merge

**Files:**
- Create: `app/src/main/java/com/dayvault/domain/VaultModels.kt`
- Create: `app/src/main/java/com/dayvault/domain/MergeEngine.kt`
- Create: `app/src/test/java/com/dayvault/domain/MergeEngineTest.kt`

- [ ] **Step 1: Write failing merge tests**

Tests cover same-ID merge, title/URL/account duplicate merge, old secret history creation, attachment de-duplication, and no deletion of local records.

- [ ] **Step 2: Run tests to verify failure**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests com.dayvault.domain.MergeEngineTest`
Expected: tests fail because merge code is not implemented.

- [ ] **Step 3: Implement merge engine**

Implement current-secret selection by `updatedAt`, move older main secret to history, merge existing history, and de-duplicate attachments.

- [ ] **Step 4: Run tests to verify pass**

Run: `.\gradlew.bat :app:testDebugUnitTest --tests com.dayvault.domain.MergeEngineTest`
Expected: all merge tests pass.

### Task 4: Persistence and Repository

**Files:**
- Create: `app/src/main/java/com/dayvault/data/VaultEntities.kt`
- Create: `app/src/main/java/com/dayvault/data/VaultDao.kt`
- Create: `app/src/main/java/com/dayvault/data/VaultDatabase.kt`
- Create: `app/src/main/java/com/dayvault/repository/VaultRepository.kt`

- [ ] **Step 1: Add Room schema**

Create entities for local accounts, encrypted records, encrypted secrets, encrypted attachments, and encrypted history.

- [ ] **Step 2: Add DAO operations**

Add account lookup, record list, record detail, upsert, and delete queries.

- [ ] **Step 3: Implement repository**

Implement registration, login verification, account switching, encrypted text/file/image saving, deletion, export payload creation, and import merge orchestration.

### Task 5: Remembered Login

**Files:**
- Create: `app/src/main/java/com/dayvault/crypto/KeystoreRememberedLogin.kt`
- Modify: `app/src/main/java/com/dayvault/repository/VaultRepository.kt`

- [ ] **Step 1: Implement Android Keystore wrapper**

Generate an AES-GCM key in Android Keystore and use it to wrap remembered vault material for the current device.

- [ ] **Step 2: Wire remember and clear actions**

Add repository methods for saving, loading, and clearing remembered login.

### Task 6: Compose UI

**Files:**
- Modify: `app/src/main/java/com/dayvault/DayVaultApp.kt`
- Create: `app/src/main/java/com/dayvault/ui/LoginScreens.kt`
- Create: `app/src/main/java/com/dayvault/ui/VaultScreens.kt`

- [ ] **Step 1: Implement register/login screens**

Allow local account registration, login, and remember-login opt-in.

- [ ] **Step 2: Implement vault list and detail screens**

Show records, display all images directly, hide text secrets until revealed, show files by metadata, and expose delete buttons with confirmation dialogs.

- [ ] **Step 3: Implement settings screen**

Support account switching, logout, clear remembered login, encrypted export, and encrypted import entry points.

### Task 7: Verification

**Files:**
- No new files expected.

- [ ] **Step 1: Run unit tests**

Run: `.\gradlew.bat :app:testDebugUnitTest`
Expected: all unit tests pass.

- [ ] **Step 2: Run debug build**

Run: `.\gradlew.bat :app:assembleDebug`
Expected: debug APK builds successfully.

- [ ] **Step 3: Manual Android check**

Install and verify registration, login, record creation, image display, file secret saving, export/import, merge history, and delete confirmation.

## Self Review

- The plan covers the spec sections for local accounts, encrypted records, file/image secrets, direct image display, deletion confirmation, export/import, merge history, and remembered login.
- No placeholder implementation step is left intentionally undefined; implementation details are decomposed into concrete files.
- Crypto and merge behavior are test-first targets because they carry the highest correctness and security risk.
