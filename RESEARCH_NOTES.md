# KothaKey — Research Notes (Android, KMP & Desktop IME)

## 1. Android Toolchain & Platform Baseline (Verified 2026-12-25)

- **AGP 9.1.1 + Gradle 9.3.1:**
  - AGP 9.x enables **built-in Kotlin** by default (`android.builtInKotlin=true`). Never apply `org.jetbrains.kotlin.android` in Android modules.
  - **AGP 9.1 + KSP Discovery:** KSP `2.2.10-2.0.2` failed with `Using kotlin.sourceSets DSL to add Kotlin sources is not allowed with built-in Kotlin`. Upgraded cleanly to **Kotlin `2.3.10` + KSP `2.3.6`** (zero workaround flags needed).
- **Google Play 2026 Target SDK & Edge-to-Edge:**
  - Apps submitted after August 31, 2026 must target **Android 16 (API 36)**, where legacy edge-to-edge opt-out is disabled.
  - Companion app calls `enableEdgeToEdge()` + `safeDrawingPadding()`.
  - IME applies `WindowInsetsCompat.Type.navigationBars()` padding dynamically to avoid overlapping gesture pills / 3-button bars.
- **16 KB Memory Page Size:**
  - Zero custom C/C++ `.so` libraries; transitive AndroidX `.so` files (`libandroidx.graphics.path.so`, `libdatastore_shared_counter.so`) verified via `zipalign -c -P 16 -v 4` (`Verification successful`).

## 2. Known Open-Source Android IME Pitfalls & KothaKey Mitigations

1. **Jetpack Compose `TextField` Composing / Backspace Bug (HeliBoard / FlorisBoard):**
   - Aggressive batch deletions while composing desync Compose's `EditingBuffer`, causing duplicated insertions or dropped spaces.
   - *Mitigation:* `SafeInputConnection` keeps edits conservative, syncs cursor offsets via `onUpdateSelection`, and uses `KEYCODE_DEL` when a text range is selected.
2. **Direct Boot / Pre-Unlock Crash:**
   - Reading Credential-Encrypted DataStore/Room while `directBootAware="true"` before first unlock throws `IllegalStateException`.
   - *Mitigation:* Gate all DataStore/Room access behind `DirectBootStorageHelper.isUserUnlocked(context)` and subscribe to `Intent.ACTION_USER_UNLOCKED` to hot-attach preferences once unlocked.
3. **Popup Candidate Release Glitch (FlorisBoard #3361) & Multi-Touch `pointerId`:**
   - Tracking touches by `actionIndex` causes stuck/ghost keys; re-hit-testing blindly on `ACTION_UP` causes finger-lift jitter to commit an adjacent key.
   - *Mitigation:* Map active touches strictly by `event.getPointerId(index)` and lock the active key with release hysteresis so the previewed key is always the committed key.
4. **Browser & Chat App `InputConnection` Quirks (Chrome / Firefox / WhatsApp / Messenger / AI Chat):**
   - Editors occasionally return `null` `InputConnection`, stale selections, or ignore `IME_ACTION_*` when `IME_FLAG_NO_ENTER_ACTION` is set.
   - *Mitigation:* Null-safe `runCatching` calls in `SafeInputConnection`, explicit `IME_FLAG_NO_ENTER_ACTION` handling, and `onUpdateSelection` tracking.
5. **Bangla Unicode & ZWJ/ZWNJ Traps:**
   - Decomposed nukta (`য+়` vs `য়`, `ড+়` vs `ড়`, `ঢ+়` vs `ঢ়`) and split two-part vowel signs (`ে+া` vs `ো`, `ে+ৗ` vs `ৌ`) break matching and backspace.
   - `র‍্য` (`\u09B0\u200D\u09CD\u09AF`) vs `র্য` (`\u09B0\u09CD\u09AF`) requires explicit `ZWJ` preservation.
   - *Mitigation:* Pure Kotlin `BanglaUnicodeNormalizer` (`commonMain`-clean, zero `java.text.Normalizer` dependency) verified by cross-platform Golden Test Vectors.
6. **OEM Gesture Bar & Low-RAM Behavior (Xiaomi / Samsung / Realme / Infinix):**
   - Avoid hardcoded bottom heights; compute key bounds dynamically from measured width, density, `heightScale`, and live `WindowInsetsCompat`.

## 3. Future Desktop IME Considerations (KMP → Windows TSF & macOS IMK)

- **Windows TSF (Text Services Framework + `mingwX64` C-ABI DLL):**
  - *Strengths:* Native system-level IME with zero JVM footprint, works cleanly across Win32, WinUI/UWP, Electron, and browsers.
  - *Challenges to plan for:*
    - **Elevated/Admin windows (UIPI) & UWP sandboxes:** TSF DLL must be registered in proper system locations (`Program Files`) with valid manifest/ACLs so sandboxed UWP/Edge/elevated apps can load it.
    - **Anti-cheat / Fullscreen games:** Some anti-cheat engines block unsigned injected DLLs — requires Authenticode code signing for production Windows distribution.
    - **ABI & 32-bit/64-bit apps:** Windows hosts may require both `x64` (primary) and optionally `x86`/ARM64 DLL registration via MSI/WiX installer.
    - **Per-Monitor DPI Scaling:** Candidate popup window must be Per-Monitor V2 DPI-aware (`SetProcessDpiAwarenessContext`) to position cleanly near the caret across mixed-DPI displays.
- **macOS InputMethodKit (`IMKInputController` + KMP `XCFramework`):**
  - *Strengths:* Clean Swift/Obj-C host consuming `macosArm64`/`macosX64` XCFramework built locally or on GitHub Actions `macos-latest`.
  - *Challenges to plan for:*
    - **Code Signing, Hardened Runtime & Notarization:** macOS requires Apple Developer ID signing + notarization for smooth installation into `/Library/Input Methods` or `~/Library/Input Methods`.
    - **Sandbox & Accessibility Constraints:** `IMKInputController` runs as a background agent (`LSBackgroundOnly`); avoid relying on Accessibility permissions where standard `IMKTextInput` client callbacks suffice.
    - **Unicode NFC/NFD Differences:** macOS APIs/filesystem frequently touch NFD forms; keeping KothaKey's Pure-Kotlin canonical normalizer in `commonMain` eliminates OS-level NFC/NFD divergence!

## 4. Phase 3 Feature Evaluation & Anti-Jitter Design Notes

- **Evaluated & Included in Phase 3 (High User Value, Tiny Footprint, 100% KMP-clean):**
  - *Original Clean-Room Lexicon + Casual-Roman Skeleton:* `<50 KB` compiled size, `<2 MB` RAM, zero GPL/MPL risk, removes Shift/Symbol friction for everyday Bangladeshi users (`amra`, `hothat`, `chad`, `dukkho`, `brahmonbaria`, `biggan`, `shringkhola`, `valobashi`).
  - *Zero-Regret Instant Word Toggle, Offline Bigrams, URL/Email Auto-English Guard, Smart Punctuation + Transient Undo, Personal Spelling Memory (Room), and Stretch Inline Pure-Kotlin Calculator (`=`) + Offline Date Chip (`LocalDateSnapshot`):* All zero-network, zero `java.*`/`android.*` in shared engines, deterministic O(1)/O(k) latency.
- **Suggestion Bar Anti-Jitter Guard (HeliBoard #2965):**
  - The top suggestion strip keeps a fixed 36dp/30dp height inside `KothaKeyCanvasView` regardless of chip count (0–3 chips) so the keyboard never jumps vertically. Long words (`ব্রাহ্মণবাড়িয়া`, `বিশ্ববিদ্যালয়`) are measured and ellipsized cleanly within their slot width.
- **Deferred to Phase 4 / Phase 5:** Visual Juktakkhor Drawer, 1-Tap `১২৩↔123` toolbar button, OTP-safe Clipboard/Snippets Vault, Emoji Picker, Voice Handoff (Phase 4); Theme Studio, Material You, Per-App Language Memory, Local JSON Export/Import (Phase 5).

## 5. Clean-Room Legal Policy

- Zero code or phonetic tables copied from GPL/MPL projects (Avro, OpenBangla, HeliBoard, FlorisBoard). All phonetic rules, layouts, and engines are authored as clean-room Kotlin.

---

## 6. Step 0 Pre-Phase-5 Audit — 7-Risk Root Cause & Best Approach Plan (2026-12-27)

Before modifying any Phase 5 feature code, all 7 critical production risks were audited directly against git history (`v0.3.0-alpha.1` vs `dev`), Room schema JSONs, manifests, CI workflows, and runtime architecture:

| # | Risk Area | Current State (Verified) | Best Engineering Approach | Why Better Than Alternatives | Verification Criteria |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **1** | **Room Schema Upgrade (`v0.3` → `v0.4`)** | `v0.3.0-alpha.1` used `version = 1` (`1.json`, untouched — zero diff vs `dev`); `dev` bumped cleanly to `version = 2` (`2.json` + `MIGRATION_1_2`). No hash drift under `v2`, **but** existing test only mocked `SupportSQLiteDatabase` via Java `Proxy`. | Keep `1.json` & `2.json` intact (bump to `3.json` + `MIGRATION_2_3` only when Phase 5 adds new tables/columns). Replace fake `Proxy` test with **real SQLite migration test via Robolectric** executing actual v1 DDL → inserting rows → running Room `MIGRATION_1_2` → verifying all rows & new v2 defaults. Never call `fallbackToDestructiveMigration()`. | Real SQLite catches SQL syntax errors, `NOT NULL DEFAULT` mismatches, column affinity bugs, and index/schema identity failures that a `Proxy` mock completely misses — without requiring an emulator on every JVM run. | Real SQLite test passes with v1 rows preserved across `v1→v2` (and `v2→v3` in Phase 5); zero `fallbackToDestructiveMigration` in codebase. |
| **2** | **`KothaKeyImeHostView` & Multi-Screen E2E** | Fixed-height `onMeasure` lock was added after the prior AVD run. Only single screen size/scale was previously captured. | Always rebuild APK **after** final UI/IME edit and run automated multi-screen E2E on `KothaKey_Lite_16K`: **Portrait**, **Landscape**, **Large `fontScale=1.4`**, and **Compact `wm size`/`wm density`** (resetting display settings in `finally {}`), logging exact tested `commit SHA` + `APK SHA-256`. | Single-resolution portrait screenshots hide Landscape clipping, large-font overflow, and compact-screen chip truncation on budget Bangladeshi Android phones. | Every new screenshot visually audited with zero overlap/clipping, `IME_STILL_SHOWN_AFTER_JUKTAKKHOR_BACK=True`, zero KothaKey logcat errors, commit & APK SHA-256 recorded. |
| **3** | **`VoiceBridgeActivity` Hardening** | Manifest has `excludeFromRecents`, `noHistory`, `singleTop`, `Theme.Translucent.NoTitleBar`, **but lacks `android:taskAffinity=""` and `onSaveInstanceState` rotation guard**. | Add `android:taskAffinity=""`, `android:launchMode="standard"` (avoiding `singleTask`/`singleInstance` early `RESULT_CANCELED` traps), `android:configChanges="orientation|screenSize|keyboardHidden"`, `onSaveInstanceState` `hasLaunchedSpeech` guard, explicit `ActivityNotFoundException`/`SecurityException`/empty-result handling, plus Robolectric tests for `VoiceBridgeActivity` → `PendingVoiceCommitStore`. | Without `taskAffinity=""`, launching `VoiceBridgeActivity` with `FLAG_ACTIVITY_NEW_TASK` from WhatsApp/Messenger pulls `MainActivity` to the foreground behind the mic dialog; `standard` + `onSaveInstanceState` prevents double-launch and preserves `onActivityResult`. | Manifest audit confirms `taskAffinity=""`, `excludeFromRecents`, `noHistory`, `standard`; Robolectric tests verify rotation safety, error fallback, field-match auto-insert, mismatch paste chip, Password block & 20s TTL. |
| **4** | **Real Direct Boot & SQLite Test Depth** | `DirectBootGuardTest` used `ContextWrapper(null)`; migration test used `Proxy` + source string check. | Upgrade `:core-data` & `:ime-service` unit tests with **Robolectric** (`testImplementation` only, never packaged in APK): test `ShadowUserManager.setUserUnlocked(false)` → zero CE DB/DataStore creation → `setUserUnlocked(true)` full recovery + `ACTION_USER_UNLOCKED` broadcast handling, plus real SQLite `v1→v2` migration test. | Robolectric exercises real Android `UserManager`, `Context`, `Room` SQLite engine, and `BroadcastReceiver` deterministically on CI and Windows in seconds without brittle mock wrappers. | Robolectric `DirectBootGuardTest` & `KothaKeyDatabaseMigrationTest` both pass cleanly on `./gradlew testDebugUnitTest`. |
| **5** | **Release-Mode RAM, Zero-Alloc `onDraw` & `gfxinfo` Jank** | Previous PSS (`65.7–83.4 MB`) was measured on **debug** APK; `proguard-rules.pro` only kept `KothaKeyInputMethodService`; `onDraw` recomputed `ascent()+descent()` per key. | Pre-compute typography baseline offsets in `KothaKeyCanvasView`; harden `proguard-rules.pro` for Room/DataStore/IME/VoiceBridge; add a non-debuggable `benchmark` (or R8-minified release) verification measuring Standalone IME Idle & Active PSS + `adb shell dumpsys gfxinfo` frame timing (`janky frames %`, p95/p99) + `onTrimMemory()` cache release. Keep single-process (no `:ime` split) unless PSS breaches target, avoiding Room/DataStore multi-process corruption. | Debug ART + Compose tooling inflates PSS by 20–35 MB vs R8 release; measuring real R8 non-debuggable PSS & `gfxinfo` gives true Play Store user performance without introducing multi-process DB race conditions. | R8 `assembleRelease` & `bundleRelease` build cleanly; Standalone R8 Idle/Active PSS + `gfxinfo` p95/jank logged in `project_progress.md`; zero `onDraw()` allocations. |
| **6** | **Play Store-Ready `KKLX` Lexicon & 500+ Emoji Scaling** | `assets/kothakey_lexicon.kklx` not yet populated; `OfflineEmojiCatalog` has 103 entries. | Generate a verified 100% clean-room `ime-service/src/main/assets/kothakey_lexicon.kklx` via `:tools-lexicon-builder` (**2,000+ curated Bangla & English words** → 15,000+ inflected Bangla forms with `BanglaSuffixSupport`, loaded async on `Dispatchers.IO`, zero GPL/LGPL/MPL/CC-BY-SA) with load-time & RAM benchmark; expand `OfflineEmojiCatalog` to **550+ everyday Unicode emojis** with bilingual Bangla/English keywords & `Paint.hasGlyph()` anti-tofu filtering. | Clean-room curated `KKLX` guarantees 100% copyright/Play Store safety, tiny binary footprint (`<100 KB`), `<15ms` non-blocking background load, and zero license contamination. | `KKLX` asset loads async (`<15ms`), exact word & emoji counts documented in `THIRD_PARTY_NOTICES.md`, unit tests verify load + search + anti-tofu filter. |
| **7** | **Repo Cleanliness & CI Security Audit** | Root is clean (`0` tracked screenshots/logs/secrets); `release-android.yml` tightened in Phase 4 (`RECORD_AUDIO`/`VIBRATE` added), but didn't yet build/audit R8 release APK/AAB or enforce Room schema safety. | Place reusable E2E runner in `scripts/e2e/run_kothakey_e2e.ps1` (gitignore `scripts/e2e/output/`); upgrade `release-android.yml` to run unit/Robolectric tests, lint, debug + R8 release build (`assembleRelease` + `bundleRelease`), BOTH debug & release Zero-Permission manifest audits, Room `fallbackToDestructiveMigration` guard, and 16 KB `zipalign` on both debug & release APKs. | Ensures every release tag is gated automatically by identical security, 16 KB, and R8 checks before publishing artifacts to GitHub Releases. | `git ls-files` shows zero secrets/logs/screenshots; `git diff` confirms CI strictly tightened with zero weakened checks. |
