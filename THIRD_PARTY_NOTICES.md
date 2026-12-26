# KothaKey — Third-Party Notices & Lexicon Provenance

## 1. Offline Bangla & English Lexicon / Bigram Provenance

- **Source:** 100% Original Clean-Room Curated KothaKey Lexicon (`engine-suggestions/.../OfflineLexiconData.kt`)
- **License:** Proprietary / Original Work (Copyright (c) 2026 Saidur Rahman)
- **GPL / MPL Verification:** **Zero** GPL, LGPL, or MPL code, rule files, or wordlists (including Avro Keyboard, OpenBangla, Ridmik, HeliBoard, or FlorisBoard dictionaries) are copied or redistributed in KothaKey.
- **Unicode Normalization:** Every Bangla lexicon entry is normalized via KothaKey's Pure-Kotlin `BanglaUnicodeNormalizer.normalize()` (NFC + canonical `য়`/`ড়`/`ঢ়` + preserved `ZWJ`/`ZWNJ`).
- **APK Size Impact:** Compact in-memory Pure-Kotlin lexicon + Casual-Roman skeleton index (`< 50 KB` compiled bytecode / `< 2 MB` runtime RAM).

## 2. Permissive Open-Source Dependencies (Google Maven & Maven Central Only)

| Library / Group | License | Usage |
| :--- | :--- | :--- |
| Kotlin Standard Library & Coroutines (`org.jetbrains.kotlin`, `org.jetbrains.kotlinx`) | Apache License 2.0 | Language runtime & structured concurrency |
| AndroidX Core, Activity, Lifecycle, DataStore, Room (`androidx.*`) | Apache License 2.0 | Android IME insets, Compose companion app, offline preferences & local Room DB |
| Jetpack Compose & Material 3 (`androidx.compose.*`) | Apache License 2.0 | Companion Settings & Sandbox UI (`:app` only) |
| JUnit 4 (`junit:junit`) | Eclipse Public License 1.0 (Test-only) | Unit testing (never packaged into APK) |

All dependencies are resolved strictly from `google()` and `mavenCentral()` with `FAIL_ON_PROJECT_REPOS`.
