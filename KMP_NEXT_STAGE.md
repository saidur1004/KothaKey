# KothaKey — KMP Next Stage Technical Handoff (Windows TSF & macOS IMK)

After Android `v1.0` launches on Google Play, KothaKey's shared core is already structured for **Kotlin Multiplatform (KMP)** expansion with minimal refactoring:

## 1. What Is Already `commonMain`-Clean (Zero `java.*` / `android.*`)
- `:engine-phonetic` — Clean-room Avro-compatible rule parser, `BanglaUnicodeNormalizer` (Pure Kotlin NFC + `র‍্য`/`র্য` ZWJ), `BanglaGraphemeSplitter`, and `891` cross-platform Golden Test Vectors (`golden_phonetic_vectors.json`).
- `:engine-suggestions` — `KothaKeySuggestionEngine`, `CasualRomanSkeleton`, `InlineUtilityEvaluator` (Calculator + injected `LocalDateSnapshot`), `BanglaSuffixSupport`, `KothaKeyBinaryLexicon` (`KKLX` v1 `ByteArray` codec), and `OfflineEmojiCatalog` (`560+` bilingual emojis).
- `:core-design` — `KothaKeyThemeSpec.kt` uses raw ARGB `Long` tokens (`DynamicThemeResolver.kt` isolates Android API 31+ lookups).
- **Portable Backup Format:** `LocalJsonBackupManager` (`formatVersion = 1`) exports Settings, Personal Spelling Memory, and Quick Snippets as plain JSON ready to sync offline across Android, Windows, and macOS.

## 2. Stage 2 — Windows PC IME (`v2.0`: KMP `mingwX64` + Native TSF C++/COM)
1. Convert `:engine-phonetic` and `:engine-suggestions` plugins from `kotlin-jvm` to `kotlin("multiplatform")` with targets: `jvm()` (Android/Desktop tests) and `mingwX64 { binaries.sharedLib { baseName = "kothakey_core" } }`.
2. Expose a thin `@CName` C-ABI surface (`kk_create_engine`, `kk_load_kklx`, `kk_feed_key`, `kk_backspace`, `kk_get_suggestions_json`, `kk_destroy_engine`) — **zero JVM required on end-user Windows PCs**.
3. Build a lightweight C++20 / COM **Text Services Framework (TSF)** DLL implementing `ITfTextInputProcessorEx`, `ITfKeyEventSink`, and a Per-Monitor V2 DPI-aware Direct2D caret-near candidate popup.
4. Package via WiX MSI installer registering both x64 (and optional x86/ARM64) COM CLSIDs; sign with Authenticode for smooth compatibility with UWP, Edge, elevated windows, and anti-cheat systems.

## 3. Stage 3 — macOS IME (`v2.5`: KMP `XCFramework` + Swift `InputMethodKit`)
1. Add `macosArm64()` and `macosX64()` KMP targets exporting `KothaKeyCore.xcframework` (built on macOS or GitHub Actions `macos-latest`).
2. Create a native Swift/Obj-C `InputMethodKit` (`IMKInputController`) bundle (`LSBackgroundOnly = true`) consuming `KothaKeyCore.xcframework` directly with a lightweight AppKit/SwiftUI caret-near candidate panel.
3. Run the exact same `891` Golden Test Vectors (`golden_phonetic_vectors.json`) on `macosArm64Test` to guarantee byte-for-byte identical Bangla Unicode output across Android, Windows, and macOS (completely immune to macOS NFD quirks).
4. Code-sign with Apple Developer ID + Hardened Runtime and notarize for installation into `~/Library/Input Methods` or `/Library/Input Methods`.
