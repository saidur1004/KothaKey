# AGENTS.md — Instructions for AI Coding Agents

Read this file completely before modifying anything in `KothaKey`.

## 1. Locked Architecture & KMP Purity Rules
- App name: `KothaKey` (`io.github.saidur1004.kothakey`)
- Modules: `:app`, `:ime-service`, `:engine-phonetic`, `:engine-suggestions`, `:core-data`, `:core-design`
- **Hybrid Android Rendering:** IME UI (`:ime-service`) **must** stay custom Android `View`/`Canvas` (NEVER put Jetpack Compose inside `InputMethodService`). Companion settings/sandbox (`:app`) uses Jetpack Compose + Material 3.
- **KMP `commonMain`-Clean Rule:** `:engine-phonetic` and `:engine-suggestions` must remain 100% pure Kotlin with **zero** `android.*` or JVM-exclusive `java.*` imports (`java.text.Normalizer`, `java.io.File`, `java.util.Locale`, `String.format`). Shared core must stay ready for future Windows (`mingwX64` DLL + TSF) and macOS (`XCFramework` + InputMethodKit) hosts.
- **Toolchain:** AGP `9.1.1` (built-in Kotlin; do **not** apply `org.jetbrains.kotlin.android` in Android modules), Gradle `9.3.1`, Kotlin `2.3.10`, KSP `2.3.6`, `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`.
- **Clean-room Rule:** Never copy GPL/MPL code or rule files from external keyboards.

## 2. Git Branching Rules (Strict)
- Strictly **2 branches** exist: `main` and `dev`. **Never create feature branches.**
- All active coding, fixes, and testing happen on `dev`.
- Merge `dev` → `main` **only** after the user explicitly tests and approves a milestone.
- Public repository: **never** commit `local.properties`, keystores (`.jks`/`.keystore`), signing passwords, tokens, or secrets.

## 3. Privacy, Security & IME Bug Guards
- **Zero-Internet:** Never add `INTERNET`, `ACCESS_NETWORK_STATE`, `READ_CONTACTS`, analytics, ads, or unverified third-party repositories. Dependencies must come strictly from `google()` and `mavenCentral()`.
- Preserve `android:allowBackup="false"`, `dataExtractionRules`, `EditorSecurityGuard` auto-incognito rules, and `DirectBootStorageHelper.isUserUnlocked` guards (including `ACTION_USER_UNLOCKED` handling).
- Route all editor mutations through `SafeInputConnection` (Compose `TextField` composing/backspace safe).
- Track multi-touch strictly by `pointerId`, lock popup key selection against lift jitter (FlorisBoard #3361 guard), and cancel hold-to-repeat timers on cancel/finish/detach.

## 4. Mandatory Quality Gate & Autonomous Release Flow
1. Run all verification commands autonomously (do not ask the user to run routine PowerShell checks or pushes unless blocked by auth/permissions):
   - `./gradlew testDebugUnitTest test lint assembleDebug --no-daemon`
   - Audit merged `AndroidManifest.xml` for zero unauthorized permissions (`INTERNET` must be absent).
   - Audit debug APK with `zipalign -c -P 16 -v 4` for 16 KB page-size compliance.
   - Audit `git status` / `git ls-files` for leaked secrets or unintended binaries.
2. Update `project_progress.md` before every push (latest commit/branch, build/test/security results, known issues, next step).
3. **On-Demand CI/CD & Mandatory Post-Tag Release Verification:**
   - Regular pushes to `dev`/`main` do **not** trigger APK builds.
   - When a testable milestone on `dev` passes all local quality gates, push `dev` and push a semantic pre-release tag (e.g., `v0.4.0-alpha.1`) to trigger `.github/workflows/release-android.yml` (which verifies tests/lint/16KB/zero-internet and publishes a GitHub Pre-release with the test APK + SHA-256 checksum).
   - **Mandatory Post-Tag Check:** NEVER report a release as ready immediately after pushing a tag. Wait (using reactive timers, never shell sleep) and verify via `gh run list` / `gh run watch` / `gh release view` (or public `https://github.com/saidur1004/KothaKey/actions` and `/releases/expanded_assets/<tag>` if `gh` CLI is not installed) that the workflow reached `success` AND both `.apk` and `.sha256` assets are live. Report the verified CI run URL, Release URL, and direct APK download URL to the user.

## 5. Testing Environment Notes
- Check host free RAM/CPU/Disk before ever creating an AVD. Do not create unnecessary emulators when the user tests milestone APKs directly on a physical Android phone.
- Do not use Playwright for this native Android IME — use JUnit, Compose UI Test, UI Automator, and ADB.
