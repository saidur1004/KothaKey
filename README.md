# KothaKey — Bangla Phonetic & English Keyboard

> **Play Store Title Target:** `KothaKey: Bangla Phonetic`  
> **Package ID:** `io.github.saidur1004.kothakey`  
> **Platform Roadmap:** Android (Primary) → Windows PC (TSF) → macOS (InputMethodKit) via shared Kotlin Multiplatform (KMP) core.

KothaKey is a privacy-first, **Zero-Internet**, ad-free keyboard built in native **Kotlin** with a clean-room Avro-compatible Bangla phonetic engine designed to surpass traditional phonetic keyboards in accuracy, ambiguity ranking, and daily productivity.

## Core Principles

- **Zero-Internet Guarantee:** Zero `INTERNET` or network permissions in `AndroidManifest.xml`. Keystrokes never leave your device.
- **No Ads & No Telemetry:** Zero tracking SDKs, zero cloud backup (`android:allowBackup="false"`), and strict auto-incognito on password, OTP, and `IME_FLAG_NO_PERSONALIZED_LEARNING` fields.
- **Hybrid Performance Architecture:**
  - **Android IME (`:ime-service`)**: Custom hardware-accelerated Android `View`/`Canvas` with 27 zero-allocation geometric vector icons, 6 fixed-height lazy sub-panels, and `<30 MB` standalone R8 RAM (`29.15 MB` Idle / `29.70 MB` Active PSS).
  - **Companion App (`:app`)**: Redesigned flat tonal Jetpack Compose + Material 3 UI (`Try`, `Themes`, `Typing`, `Saved`, and unified dialogs) with decoupled `System / Light / Dark` App Appearance and 6 high-contrast Keyboard themes (`Light`, `Dark`, `OLED True Black`, `Soft Slate`, `Heritage Minimal`, Android 12+ `Material You`).
- **KMP-Ready Clean-Room Shared Core:** `:engine-phonetic` and `:engine-suggestions` are 100% pure Kotlin (`commonMain`-clean, zero `java.*` or `android.*` lock-in) so the exact same phonetic engine and Golden Test Vectors power future Windows (TSF + `mingwX64` DLL) and macOS (InputMethodKit + XCFramework) hosts.

## Modules

| Module | Type | Responsibility |
| :--- | :--- | :--- |
| `:app` | Android Application | Onboarding, IME setup wizard, theme switcher, Live Typing Sandbox (Compose + M3) |
| `:ime-service` | Android Library | `InputMethodService`, `EditorSecurityGuard`, `SafeInputConnection`, Custom Canvas Keyboard View |
| `:engine-phonetic` | Pure Kotlin (`commonMain`-clean) | Clean-room Avro-compatible phonetic engine, Pure Kotlin NFC/ZWJ normalizer, Golden Test Vectors |
| `:engine-suggestions` | Pure Kotlin (`commonMain`-clean) | Offline dictionary/suggestion engine, Bangladeshi fuzzy aliases & personal frequency ranker |
| `:core-data` | Android Library | DataStore Preferences (`@Volatile` snapshot cache), Direct Boot safety helper, Room local DB |
| `:core-design` | Android Library | Shared theme palettes, key shape tokens, visual geometry specs |

## Build Requirements

- **JDK:** 21 LTS (bytecode target 17)
- **Gradle:** 9.3.1 (wrapper included)
- **AGP:** 9.1.1 (built-in Kotlin, Kotlin `2.3.10`, KSP `2.3.6`)
- **Android SDK Baseline:** `minSdk = 26` (Android 8.0), `compileSdk = 36`, `targetSdk = 36` (Android 16)
- **16 KB Page Size:** Verified via `zipalign -c -P 16 -v 4`

## Local Build & Verification

Create a gitignored `local.properties` pointing to your Android SDK:

```properties
sdk.dir=/path/to/Android/Sdk
```

Run tests, lint, and debug APK build:

```bash
./gradlew testDebugUnitTest test lint assembleDebug
```

*(On Windows PowerShell, use `.\gradlew.bat`.)*

## CI/CD & Branching Model

- **Branches:** Strictly two branches — `main` (approved milestones) and `dev` (active work).
- **On-Demand CI/CD:**
  - `.github/workflows/release-android.yml` builds and attaches test APKs + SHA-256 checksums to GitHub Releases **only** on version tags (`v*`) or manual `workflow_dispatch` (never on regular pushes).
  - `.github/workflows/pr-check.yml` runs fast shared-core unit tests + KMP purity + Zero-Internet/secret guards on pull requests to `main`.

## Documentation Index

- [PROJECT_ROADMAP.md](PROJECT_ROADMAP.md) — Phased roadmap (Android v1.0 RC → Optional AI Add-on → Windows TSF → macOS IMK) & Avro-superior feature plan
- [AI_ROADMAP.md](AI_ROADMAP.md) — Future Zero-Internet-safe AI Architecture, ADR-001 (Optional Add-on / Local / BYO Key), `AiSafetyPolicy` & KMP contract
- [ARCHITECTURE.md](ARCHITECTURE.md) — Clean Architecture, KMP strategy, OS IME bridges, single-process R8 RAM profile & state machine
- [RESEARCH_NOTES.md](RESEARCH_NOTES.md) — Competitor analysis, Android IME pitfalls, 7-risk root-cause hardening audit & Desktop IME notes
- [TESTING_CHECKLIST.md](TESTING_CHECKLIST.md) — Unit, Robolectric, Native SQLite Migration, Golden Vector & Multi-Screen 16 KB AVD E2E matrix
- [PRIVACY_POLICY.md](PRIVACY_POLICY.md) & [docs/privacy-policy.html](docs/privacy-policy.html) — Public bilingual Privacy Policy (GitHub Pages ready)
- [PLAY_STORE_LISTING.md](PLAY_STORE_LISTING.md) & [PLAY_STORE_RELEASE_GUIDE.md](PLAY_STORE_RELEASE_GUIDE.md) — Play Store metadata, Data Safety, keystore signing & Closed Testing guide
- [KMP_NEXT_STAGE.md](KMP_NEXT_STAGE.md) — Technical handoff for Windows TSF (`mingwX64`) & macOS InputMethodKit (`XCFramework`)
- [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) — Clean-room lexicon provenance (`3,022` `KKLX` words, `560+` emojis) & permissive dependencies
- [project_progress.md](project_progress.md) — Live engineering handoff log
- [AGENTS.md](AGENTS.md) — Strict rules for AI coding agents

## License

Copyright (c) 2026 Saidur Rahman. **All Rights Reserved (Proprietary)** — see [LICENSE](LICENSE) for details (subject to future licensing updates).
