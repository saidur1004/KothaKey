# KothaKey — Third-Party Notices & Lexicon Provenance

## 1. Offline Bangla & English Lexicon / Bigram Provenance

- **Current Bundled Lexicon:** 100% Original Clean-Room Curated KothaKey Seed Lexicon (`engine-suggestions/.../OfflineLexiconData.kt`: ~256 pre-normalized NFC Bangla roots expanding to ~2,500+ forms via `BanglaSuffixSupport`, ~165 Casual-Roman aliases, ~124 English words, and 28 Bangla/English bigram heads).
- **License:** Proprietary / Original Work (Copyright (c) 2026 Saidur Rahman)
- **GPL / MPL / CC-BY-SA Verification:** **Zero** GPL, LGPL, MPL, or CC-BY-SA code, rule files, or wordlists (including Avro Keyboard, OpenBangla, Ridmik, HeliBoard, or FlorisBoard dictionaries) are copied or redistributed in KothaKey.
- **Unicode Normalization:** Every Bangla lexicon entry is normalized via KothaKey's Pure-Kotlin `BanglaUnicodeNormalizer.normalize()` (NFC + canonical `য়`/`ড়`/`ঢ়` + preserved `ZWJ`/`ZWNJ`).

## 2. Scaling to 15,000–50,000+ Words (`:tools-lexicon-builder` Drop-In Guide)

KothaKey includes a KMP-clean compact binary lexicon reader (`KothaKeyBinaryLexicon`, format `KKLX` v1, zero `java.io.File`) and a dev-only JVM CLI (`:tools-lexicon-builder`, never packaged in the APK):

1. **Allowed Corpus Licenses ONLY:** `CC0`, `PUBLIC_DOMAIN`, `MIT`, `APACHE-2.0`, `CC-BY`, or `ORIGINAL_PROPRIETARY`. The builder CLI hard-rejects `GPL`, `LGPL`, `MPL`, `AGPL`, and `CC-BY-SA`.
2. **Candidate Permissive Sources (for future verification & drop-in):**
   - Public-domain / CC0 Bengali literary or frequency wordlists with documented provenance.
   - MIT / Apache-2.0 / CC0 English frequency lists (e.g., Google Trillion Word / SCOWL permissive subset after license audit).
3. **Build & Drop-In Command:**
   ```bash
   ./gradlew :tools-lexicon-builder:run --args="--license CC0 --bangla bn_words.tsv --english en_words.tsv --out ime-service/src/main/assets/kothakey_lexicon.kklx"
   ```
   - Automatically normalizes every Bangla word via `BanglaUnicodeNormalizer`, deduplicates, ranks by frequency, and enforces the `<= 2.5 MB` size ceiling.
   - `KothaKeyInputMethodService` automatically loads `assets/kothakey_lexicon.kklx` asynchronously on `Dispatchers.IO` if present.

## 3. Permissive Open-Source Dependencies (Google Maven & Maven Central Only)

| Library / Group | License | Usage |
| :--- | :--- | :--- |
| Kotlin Standard Library & Coroutines (`org.jetbrains.kotlin`, `org.jetbrains.kotlinx`) | Apache License 2.0 | Language runtime & structured concurrency |
| AndroidX Core, Activity, Lifecycle, DataStore, Room (`androidx.*`) | Apache License 2.0 | Android IME insets, Compose companion app, offline preferences & local Room DB (`v2`) |
| Jetpack Compose & Material 3 (`androidx.compose.*`) | Apache License 2.0 | Companion Settings & Sandbox UI (`:app` only) |
| JUnit 4 (`junit:junit`) | Eclipse Public License 1.0 (Test-only) | Unit testing (never packaged into APK) |

All dependencies are resolved strictly from `google()` and `mavenCentral()` with `FAIL_ON_PROJECT_REPOS`.
