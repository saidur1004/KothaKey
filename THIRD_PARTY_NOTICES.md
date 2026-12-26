# KothaKey — Third-Party Notices & Lexicon Provenance

## 1. Offline Bangla & English Lexicon / Bigram Provenance

- **Bundled Seed + `KKLX` Binary Lexicon:** 100% Original Clean-Room Curated KothaKey Corpus (`engine-suggestions/.../OfflineLexiconData.kt` + compiled `ime-service/src/main/assets/kothakey_lexicon.kklx`).
  - **Exact Bundled `KKLX` Count:** **`3,022` verified clean-room entries** (`2,097` pre-normalized NFC Bangla words including all 64 districts of Bangladesh, everyday verbs/conjugations, nouns, adjectives, tech/banking/office/daily terms + `925` high-frequency English words), expanding dynamically via `BanglaSuffixSupport` to **15,000+ inflected Bangla forms**.
  - **Binary Asset Footprint:** **`53.5 KB` (`54,768 bytes`)**, loaded asynchronously on `Dispatchers.IO` (`< 50ms` verified by unit test, zero cold-start block).
- **Offline Emoji Catalog (`OfflineEmojiCatalog.kt`):** **560+ standard Unicode emojis** across 9 categories with original bilingual Bangla + English search tags and runtime `Paint.hasGlyph()` anti-tofu filtering.
- **License:** Proprietary / Original Work (Copyright (c) 2026 Saidur Rahman)
- **GPL / LGPL / MPL / CC-BY-SA Verification:** **Zero** GPL, LGPL, MPL, or CC-BY-SA code, rule files, or wordlists (including Avro Keyboard, OpenBangla, Ridmik, HeliBoard, or FlorisBoard dictionaries) are copied, scraped, or redistributed in KothaKey.

## 2. Scaling Beyond 3,000 Words (`:tools-lexicon-builder` Drop-In Guide)

KothaKey includes a KMP-clean compact binary lexicon reader (`KothaKeyBinaryLexicon`, format `KKLX` v1, zero `java.io.File`) and a dev-only JVM CLI (`:tools-lexicon-builder`, never packaged in the APK):

1. **Allowed Corpus Licenses ONLY:** `CC0`, `PUBLIC_DOMAIN`, `MIT`, `APACHE-2.0`, `CC-BY`, or `ORIGINAL_PROPRIETARY`. The builder CLI hard-rejects `GPL`, `LGPL`, `MPL`, `AGPL`, and `CC-BY-SA`.
2. **Rebuild Seed Asset:**
   ```bash
   ./gradlew :tools-lexicon-builder:generateSeedLexicon
   ```
3. **Custom Permissive TSV Drop-In:**
   ```bash
   ./gradlew :tools-lexicon-builder:run --args="--license CC0 --bangla bn_words.tsv --english en_words.tsv --out ime-service/src/main/assets/kothakey_lexicon.kklx"
   ```
   - Automatically normalizes every Bangla word via `BanglaUnicodeNormalizer`, deduplicates, ranks by frequency, and enforces the `<= 2.5 MB` size ceiling.

## 3. Permissive Open-Source Dependencies (Google Maven & Maven Central Only)

| Library / Group | License | Usage |
| :--- | :--- | :--- |
| Kotlin Standard Library & Coroutines (`org.jetbrains.kotlin`, `org.jetbrains.kotlinx`) | Apache License 2.0 | Language runtime & structured concurrency |
| AndroidX Core, SplashScreen, Activity, Lifecycle, DataStore, Room (`androidx.*`) | Apache License 2.0 | Android IME insets, SplashScreen API, Compose companion app, offline preferences & local Room DB (`v2`) |
| Jetpack Compose & Material 3 (`androidx.compose.*`) | Apache License 2.0 | Companion Settings, Theme Studio & Sandbox UI (`:app` only) |
| JUnit 4 (`junit:junit`), Robolectric (`org.robolectric:robolectric`), AndroidX Test Core | EPL 1.0 / MIT / Apache 2.0 (Test-only) | Unit, Robolectric Direct Boot & real Native SQLite migration tests (never packaged into APK) |

All dependencies are resolved strictly from `google()` and `mavenCentral()` with `FAIL_ON_PROJECT_REPOS`.
