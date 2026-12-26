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
