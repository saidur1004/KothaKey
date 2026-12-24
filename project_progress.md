# KothaKey — Project Progress & Handoff Log

> Always update this file before pushing to GitHub so any developer or AI agent on another device can resume immediately.

## Snapshot

- **Project:** KothaKey (`io.github.saidur1004.kothakey`)
- **Local Path:** `D:\NativeAppProjects\KothaKey`
- **Remote:** `https://github.com/saidur1004/KothaKey.git` (Public, Proprietary `LICENSE`)
- **Current Version:** `0.1.0-alpha01`
- **Current Phase:** Step A (Foundation + KMP Purity + On-Demand CI/CD) verified on `main` & `dev` → Proceeding to Phase 1 (Vertical Slice Custom Canvas IME) on `dev`
- **Branches:** Strictly 2 branches — `main` (clean approved baseline) and `dev` (active development)

## Verified Local Environment (2026-12-25)

- **OS:** Windows 11 Pro (`10.0.26300`)
- **CPU:** AMD Ryzen 5 PRO 5650GE (6 cores / 12 threads, Virtualization enabled)
- **RAM:** `13.9 GB` total (`6.1 GB` free after cleanup — healthy for builds; milestone APKs tested on physical Android phone)
- **Disk Free:** `C:` `113.6 GB`, `D:` `79.5 GB`
- **JDK:** Temurin OpenJDK `21.0.12.1 LTS`
- **Android SDK:** `C:\Users\saidu\AppData\Local\Android\Sdk` (gitignored `local.properties`; `android-34/35/36/37.0`, `build-tools 36.0.0`, `ndk 28.2.13676358`, `platform-tools`)
- **Git / CLI:** Git `2.55.0.windows.5` (`Saidur Rahman`); `gh` CLI not installed locally (releases triggered via tag push → GitHub Actions `softprops/action-gh-release`)

## Completed Work (Step A Baseline)

1. Upgraded `:engine-phonetic` `BanglaUnicodeNormalizer.kt` to **100% Pure Kotlin (`commonMain`-clean)** — removed `java.text.Normalizer` dependency, added canonical nukta (`য়`/`ড়`/`ঢ়`) + two-part vowel sign (`ো`/`ৌ`) folding + explicit `ZWJ`/`ZWNJ` preservation + cross-platform Golden Test Vectors.
2. Strengthened Direct Boot safety in `KothaKeyInputMethodService.kt` with `ACTION_USER_UNLOCKED` receiver so pre-unlock boot seamlessly attaches DataStore once unlocked.
3. Added proprietary root `LICENSE` file.
4. Added On-Demand GitHub Actions CI/CD:
   - `.github/workflows/release-android.yml` — runs **only** on `v*` tags or `workflow_dispatch` (unit tests, lint, debug/test APK, Zero-Internet manifest audit, 16 KB `zipalign`, SHA-256 checksum, GitHub Pre-release/Release).
   - `.github/workflows/pr-check.yml` — runs **only** on `pull_request` to `main` or `workflow_dispatch` (secret guard, Zero-Internet guard, KMP purity guard, fast shared-core unit tests).
5. Updated all 8 mandatory docs (`README.md`, `ARCHITECTURE.md`, `PROJECT_ROADMAP.md`, `RESEARCH_NOTES.md`, `PRIVACY_AND_SECURITY.md`, `TESTING_CHECKLIST.md`, `AGENTS.md`, `project_progress.md`) with KMP Android→Windows(TSF)→macOS(IMK) strategy and Avro-superior Bangla phonetic roadmap.

## Build, Test & Security Verification Log (Step A)

- **Toolchain:** AGP `9.1.1`, Gradle `9.3.1`, Kotlin `2.3.10`, KSP `2.3.6`, Compose BOM `2026.06.00`, Room `2.8.4`, DataStore `1.2.1`, `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`.
- **Verification:** `.\gradlew.bat testDebugUnitTest test lint assembleDebug --no-daemon` + Zero-Internet manifest audit + 16 KB `zipalign` + KMP purity check (zero `java.*`/`android.*` imports in shared engines).

## Known Issues / Notes

- `ANDROID_HOME`/`ANDROID_SDK_ROOT` env vars are unset on this machine; builds use gitignored `local.properties`.
- `gh` CLI is not installed locally; automated GitHub Pre-releases run via GitHub Actions on `v*` tag push.

## Next Step

- On `dev` branch ONLY (do not merge into `main` until user approves): build **Phase 1 — Vertical Slice Custom Canvas IME** + **Live Typing Sandbox** + comprehensive unit tests, then publish `v0.1.0-alpha.1` pre-release APK.
