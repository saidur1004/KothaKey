# KothaKey — Bangla Phonetic & English Android Keyboard

> **Play Store Title Target:** `KothaKey: Bangla Phonetic`  
> **Package ID:** `io.github.saidur1004.kothakey`  
> **Status:** Foundation / Bootstrap (`0.1.0-alpha01`) — 6-module Clean Architecture skeleton ready for Vertical Slice Canvas IME.

KothaKey is a privacy-first, **Zero-Internet**, ad-free Android keyboard built in native **Kotlin** with a clean-room Avro-style Bangla phonetic typing engine and English QWERTY support.

## Core Principles

- **Zero-Internet Guarantee:** No `INTERNET` permission in `AndroidManifest.xml`. Your keystrokes never leave your device.
- **No Ads & No Tracking:** Zero analytics, zero ad SDKs, zero cloud backup (`android:allowBackup="false"`).
- **Sensitive Field Auto-Incognito:** Automatically disables learning, composing, and clipboard capture in password, OTP, and `IME_FLAG_NO_PERSONALIZED_LEARNING` fields.
- **Hybrid Performance Architecture:**
  - **Keyboard (`:ime-service`)**: Lightweight custom hardware-accelerated Android `View`/`Canvas` for low RAM and sub-frame touch latency.
  - **Companion App (`:app`)**: Jetpack Compose + Material 3 with minimal, high-contrast design and 5 curated theme presets (`Light`, `Dark`, `OLED True Black`, `Soft Slate`, `Heritage Minimal`).
- **Clean-Room Phonetic Engine (`:engine-phonetic`)**: Pure Kotlin/JVM module with zero Android dependencies and zero copied GPL/MPL code.

## Modules

| Module | Type | Responsibility |
| :--- | :--- | :--- |
| `:app` | Android Application | Onboarding, IME setup wizard, theme preview & settings (Jetpack Compose + Material 3) |
| `:ime-service` | Android Library | `InputMethodService`, `EditorSecurityGuard`, `SafeInputConnection`, Custom Canvas Keyboard View |
| `:engine-phonetic` | Pure Kotlin / JVM | Clean-room Avro-style phonetic parser, raw buffer, Bangla Unicode NFC & ZWJ/ZWNJ normalizer |
| `:engine-suggestions` | Pure Kotlin / JVM | Offline dictionary/suggestion contract & local frequency ranker |
| `:core-data` | Android Library | DataStore Preferences (`@Volatile` snapshot cache), Direct Boot safety helper, Room local DB |
| `:core-design` | Android Library | Shared theme color palettes, key shape tokens, visual configuration |

## Build Requirements

- **JDK:** 21 LTS (bytecode target 17)
- **Gradle:** 9.3.1 (via wrapper)
- **AGP:** 9.1.1 (built-in Kotlin, Kotlin `2.3.10`, KSP `2.3.6`)
- **SDK Baseline:** `minSdk = 26` (Android 8.0), `compileSdk = 36`, `targetSdk = 36` (Android 16)
- **16 KB Page Size:** Pure managed Kotlin/JVM code; `jniLibs.useLegacyPackaging = false`

## Local Build & Verification

Create a `local.properties` file (never commit it!) pointing to your Android SDK:

```properties
sdk.dir=/path/to/Android/Sdk
```

Run tests, lint, and debug build:

```bash
./gradlew testDebugUnitTest test
./gradlew lint
./gradlew assembleDebug
```

*(On Windows PowerShell, use `.\gradlew.bat`.)*

## Branching Model

- `main`: Clean approved milestones only.
- `dev`: Active development branch. No extra feature branches.

## Documentation Index

- [PROJECT_ROADMAP.md](PROJECT_ROADMAP.md) — Phased plan and locked decisions
- [ARCHITECTURE.md](ARCHITECTURE.md) — 6-module design, DataStore snapshot & state machine
- [RESEARCH_NOTES.md](RESEARCH_NOTES.md) — Competitor insights, IME pitfalls & Android 16 notes
- [TESTING_CHECKLIST.md](TESTING_CHECKLIST.md) — Unit, UI Automator/ADB & OEM/app test matrix
- [PRIVACY_AND_SECURITY.md](PRIVACY_AND_SECURITY.md) — Zero-Internet audit & Play Store Data Safety prep
- [project_progress.md](project_progress.md) — Live engineering handoff log
- [AGENTS.md](AGENTS.md) — Rules for AI coding agents working on KothaKey
