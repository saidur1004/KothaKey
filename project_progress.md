# KothaKey — Project Progress & Handoff Log

> Always update this file before pushing to GitHub so any developer or AI agent on another device can resume immediately.

## Snapshot

- **Project:** KothaKey (`io.github.saidur1004.kothakey`)
- **Local Path:** `D:\NativeAppProjects\KothaKey`
- **Remote:** `https://github.com/saidur1004/KothaKey.git` (public, empty at bootstrap time)
- **Current Version:** `0.1.0-alpha01`
- **Current Phase:** Bootstrap / Foundation complete → waiting for user review & push approval before starting Phase 6 (Vertical Slice Custom Canvas IME)
- **Branches:** `main` (clean skeleton + docs), `dev` (active working branch, currently at same commit as `main` — not pushed yet)
- **Remote Push Status:** Pending user approval (not pushed yet)

## Verified Local Environment (2026-12-25)

- **OS:** Windows 11 Pro (`10.0.26300`)
- **CPU:** AMD Ryzen 5 PRO 5650GE (6 cores / 12 threads, Virtualization enabled)
- **RAM:** 13.9 GB total (~3.3 GB free at inspection time — keep future AVD lightweight!)
- **Disk Free:** `C:` 109.9 GB, `D:` 79.7 GB
- **JDK:** Temurin OpenJDK `21.0.12.1 LTS` (`JAVA_HOME` configured); Android Studio JBR also present
- **Android SDK:** `C:\Users\saidu\AppData\Local\Android\Sdk` (via `local.properties`; env vars `ANDROID_HOME`/`ANDROID_SDK_ROOT` currently unset)
  - Platforms installed: `android-34`, `android-35`, `android-36`, `android-37.0`
  - Build-Tools: `34.0.0`, `35.0.0`, `36.0.0`
  - NDK: `28.2.13676358`, CMake: `3.22.1`, Platform-Tools (`adb`) installed
- **Gradle Wrapper Cache:** `gradle-9.3.1-bin` and `gradle-9.3.1-all` cached locally
- **Git:** `2.55.0.windows.5` (`user.name=Saidur Rahman`)

## Completed Work

1. Researched AGP 9.1.x built-in Kotlin, Kotlin 2.2.10 + Compose Compiler rules, Android 16 (API 36) Google Play requirement, mandatory edge-to-edge, 16 KB page size compliance, and open-source IME bugs (Compose TextField composing/backspace, Direct Boot, `pointerId` multi-touch, `WindowInsetsCompat`).
2. Created 6-module Gradle project skeleton under `D:\NativeAppProjects\KothaKey`:
   - `:app` (Jetpack Compose + Material 3 companion dashboard with Zero-Internet badge, IME setup controls, live mini keyboard preview & 5-theme preset selector)
   - `:ime-service` (`KothaKeyInputMethodService`, `EditorSecurityGuard`, `SafeInputConnection`, `KothaKeyCanvasView` stub with `pointerId`-keyed multi-touch & Android 16 edge-to-edge insets)
   - `:engine-phonetic` (Pure Kotlin/JVM: `BanglaUnicodeNormalizer`, `PhoneticSession` contract + `PassthroughPhoneticSession` stub)
   - `:engine-suggestions` (Pure Kotlin/JVM: `SuggestionEngine` contract + `NoOpSuggestionEngine` stub)
   - `:core-data` (`KeyboardConfig`, `DirectBootStorageHelper`, `KeyboardPreferencesRepository` with `@Volatile` snapshot, `KothaKeyDatabase` Room schema)
   - `:core-design` (5 locked premium presets: `Light`, `Dark`, `OLED True Black`, `Soft Slate`, `Heritage Minimal`)
3. Added `.gitignore` (strictly excluding `local.properties`, keystores, secrets, build outputs).
4. Generated official Gradle 9.3.1 wrapper (`gradlew`, `gradlew.bat`, `gradle-wrapper.jar`).
5. Created all 8 mandatory root docs (`README.md`, `project_progress.md`, `PROJECT_ROADMAP.md`, `ARCHITECTURE.md`, `RESEARCH_NOTES.md`, `TESTING_CHECKLIST.md`, `PRIVACY_AND_SECURITY.md`, `AGENTS.md`).
6. Initialized Git repo with `main` and `dev` branches and remote `origin`.

## Build, Test & Security Verification Log (2026-12-25)

- **Toolchain Finalized:** AGP `9.1.1`, Gradle `9.3.1` (wrapper generated), Kotlin `2.3.10`, KSP `2.3.6`, Compose BOM `2026.06.00`, Room `2.8.4`, DataStore `1.2.1`, `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`.
- **Resolved Bootstrap Issue:** KSP `2.2.10-2.0.2` triggered AGP 9.1's strict `disallowKotlinSourceSets` error; upgraded cleanly to Kotlin `2.3.10` + KSP `2.3.6` without disabling the safeguard. Also escaped `:` in gitignored `local.properties` (`PropertyEscape` lint fix), replaced deprecated `scaledDensity` in `KothaKeyCanvasView` with `TypedValue.applyDimension`, and added a minimal adaptive vector app icon.
- **`./gradlew testDebugUnitTest test lint assembleDebug --no-daemon`:** **BUILD SUCCESSFUL (43s)** — 0 lint errors across all Android modules.
- **Unit Tests (14 / 14 passed, 0 failures, 0 errors):**
  - `:engine-phonetic` (`BanglaUnicodeNormalizerTest`): 4/4
  - `:engine-suggestions` (`SuggestionEngineTest`): 1/1
  - `:core-design` (`KothaKeyThemeSpecTest`): 3/3
  - `:core-data` (`KeyboardConfigTest`): 1/1
  - `:ime-service` (`EditorSecurityGuardTest`): 4/4
  - `:app` (`AppMetadataTest`): 1/1
- **Merged Manifest Permission Audit:** **PASS** — ZERO `INTERNET`, ZERO `ACCESS_NETWORK_STATE`, ZERO contacts/storage/location permissions. Only internal AndroidX signature permission (`DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`) and `BIND_INPUT_METHOD` on `KothaKeyInputMethodService`. `android:allowBackup="false"`, `android:extractNativeLibs="false"`, `android:directBootAware="true"`.
- **Debug APK & 16 KB Alignment Audit:**
  - `app-debug.apk`: **12.67 MB** (includes debug Compose tooling + all 4 ABIs; release AAB with R8 will be much smaller).
  - Native `.so` libraries: zero custom code; only official AndroidX `libandroidx.graphics.path.so` and `libdatastore_shared_counter.so`.
  - `zipalign -c -P 16 -v 4 app-debug.apk`: **Verification successful (exit 0)**.

## Known Issues / Notes

- `ANDROID_HOME` and `ANDROID_SDK_ROOT` are not set globally on this Windows machine; builds rely on gitignored `local.properties`.
- Free RAM was ~3.3 GB during inspection; when testing on an emulator later, close heavy background apps and use a lightweight API 35/36 x86_64 image (2 GB RAM) or prefer a physical Android device via ADB.
- `:engine-phonetic` currently uses `PassthroughPhoneticSession` stub; real clean-room Avro-style phonetic rules will be built TDD-first after the Vertical Slice Canvas IME.

## Next Step

1. After user approval: push `main` and `dev` to `origin`.
2. On `dev`: implement **Vertical Slice Custom Canvas IME** (full QWERTY + Number/Symbol rows, Bangla phonetic key hints, Shift/Backspace/Space/Enter rendering, haptic feedback, key popup preview, `SafeInputConnection` commit/delete).
