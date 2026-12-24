# AGENTS.md — Instructions for AI Coding Agents

Read this file completely before modifying anything in `KothaKey`.

## 1. Locked Architecture & Project Identity
- App name: `KothaKey` (`io.github.saidur1004.kothakey`)
- Modules: `:app`, `:ime-service`, `:engine-phonetic`, `:engine-suggestions`, `:core-data`, `:core-design`
- IME UI **must** stay custom Android `View`/`Canvas` (do NOT put Jetpack Compose inside `InputMethodService`).
- Companion settings UI uses Jetpack Compose + Material 3.
- `:engine-phonetic` and `:engine-suggestions` must remain pure Kotlin/JVM (no Android dependencies).
- Toolchain: AGP `9.1.1` (built-in Kotlin, Kotlin `2.3.10`, KSP `2.3.6` — do **not** apply `org.jetbrains.kotlin.android` in Android modules), Gradle `9.3.1`, `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`.
- Clean-room rule: **never** copy GPL/MPL code from external keyboards.

## 2. Git Branching Rules (Strict)
- Only **2 branches** exist: `main` and `dev`. **Do not create feature branches.**
- All coding, fixes, and tests happen on `dev`.
- Merge `dev` → `main` only after a milestone is fully verified and approved by the user.
- Public repository: **never** commit `local.properties`, keystores, signing passwords, tokens, or secrets.

## 3. Privacy & Security Rules
- **Never** add `INTERNET`, `ACCESS_NETWORK_STATE`, analytics, ads, or unverified third-party repositories.
- Dependencies must come only from `google()` and `mavenCentral()`.
- Preserve `android:allowBackup="false"`, `EditorSecurityGuard` auto-incognito rules, and `DirectBootStorageHelper` guards.
- Avoid Jetpack Compose TextField composing regressions: route all editor mutations through `SafeInputConnection`.
- Track multi-touch strictly by `pointerId`, never array index.

## 4. Mandatory Quality Gate (Before Every Push)
1. Run `./gradlew testDebugUnitTest test` (or `.\gradlew.bat` on Windows).
2. Run `./gradlew lint`.
3. Run `./gradlew assembleDebug`.
4. Audit merged manifest for zero unauthorized permissions (`INTERNET` must be absent).
5. Check `git status` for leaked secrets or unintended binaries.
6. Update `project_progress.md` with exact changes, branch/commit, test results, known issues, and next steps.

## 5. Testing Note
- Do not use Playwright for this native Android IME. Use JUnit, Compose UI Test, UI Automator, and ADB.
- Check host RAM/CPU/Disk before ever creating an AVD (this machine had ~3.3 GB free RAM at bootstrap).
