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

---

## 7. Deep Audit → Best Plan (`v0.4.1` Real-Phone WhatsApp & Production Hardening — 2026-12-28)

Comprehensive audit of `v0.3.0-alpha.1..dev`, Room schemas, manifests, CI workflow, and real-device WhatsApp logs across all 7 areas:

### 1) WhatsApp Ghost Composing (`Ki kori` → Send → `kori` resurfacing)
- **(ক) বর্তমান অবস্থা ও রুট-কজ:** `onStartInputView(info, restarting)` আগে `restarting == true` হলে পুরোনো `rawWordBuffer` (`kori`) পুনরায় `setComposingText()` দিয়ে ইনজেক্ট করত। WhatsApp-এ Send চাপলে হোস্ট অ্যাপ বক্স খালি করে `onUpdateSelection(0,0,-1,-1)` ও `restartInput(restarting=true)` পাঠায়—ফলে `kori` আবার ফিরে আসত। এছাড়া `onFinishInput()` ওভাররাইড ছিল না এবং হোস্ট ক্লিয়ার হওয়ার পর `onUpdateSelection` আসার আগেই দ্রুত পরের অক্ষর টাইপ করলে সাব-ফ্রেম রেস-কন্ডিশন (stale `rawWordBuffer` prepending) ঘটতে পারত।
- **(খ) বেস্ট ইঞ্জিনিয়ারিং অ্যাপ্রোচ:** (১) `onStartInput()`, `onStartInputView()`, ও `onFinishInput()` তিন জায়গাতেই পুরোনো `rawWordBuffer` নিঃশর্তভাবে রিসেট (কখনো রি-ইনজেক্ট নয়); (২) `ComposingSyncGuard` দিয়ে `onUpdateSelection` এ `candidates=-1,-1` বা `sel=0,0` + খালি `getTextBeforeCursor(4)` পেলে (এমনকি `expectingOwnUpdate=true` থাকলেও) বাফার রিসেট এবং খালি বক্সে কোনো `setComposingText`/`commitText` না চালানো; (৩) `onCommitText()`-এ অ-খালি `rawWordBuffer`-এ যোগ করার আগে `getTextBeforeCursor(1)` খালি পেলে বাফার আগে ক্লিয়ার করে নেওয়া।
- **(গ) বিকল্পের তুলনা ও সম্ভাব্য সাইড-ইফেক্ট:** ইংরেজি মোডে composing পুরোপুরি বন্ধ করে `commitText` দিলে বাংলা-টগল (`বাং করি`) ও ইনলাইন ক্যালকুলেটর/সাজেশন রিপ্লেসমেন্ট হারাবে; তাই composing-synced + strict invalidation guard সবচেয়ে নির্ভরযোগ্য (Gboard/HeliBoard প্যাটার্ন)। সাইড-ইফেক্ট: কনফিগারেশন রোটেশনে অসম্পূর্ণ composing শব্দ স্বয়ংক্রিয়ভাবে ফিনিশ/ক্লিয়ার হবে, যা WhatsApp ghost bug-এর চেয়ে অনেক নিরাপদ।
- **(ঘ) ভেরিফিকেশন টেস্ট:** `ComposingSyncGuardTest` + আসল Robolectric `KothaKeyImeServiceRegressionTest` (Case A: Send+`restartInput`, Case B: Send+only `onUpdateSelection`, Case C: `onFinishInput`, Case D: Send-এর পর `onUpdateSelection` ছাড়াই দ্রুত `'h'` টাইপ → `'h'`, কখনো `'korih'` নয়)।

### 2) Incognito মোডে বাংলা লক (`English Only` বাগ)
- **(ক) বর্তমান অবস্থা ও রুট-কজ:** `EditorSecurityGuard` পাসওয়ার্ড এবং `IME_FLAG_NO_PERSONALIZED_LEARNING` একসাথে `isSensitiveField`-এ রাখায় Chrome Incognito-তেও বাংলা লক ও `English Only` দেখাত।
- **(খ) বেস্ট ইঞ্জিনিয়ারিং অ্যাপ্রোচ:** `EditorPolicy`-তে `isPasswordField` বনাম `isIncognitoField` আলাদা করা। সাধারণ Incognito ফিল্ডে বাংলা ফোনেটিক, `বাং ↔ EN` সুইচ ও স্ট্যাটিক অফলাইন সাজেশন (`includePersonalMemory = false`) চালু (`Incognito • Learning Off`); কেবল `isPasswordField` (ও Email/URI/Numeric) English ASCII লক।
- **(গ) বিকল্পের তুলনা ও সম্ভাব্য সাইড-ইফেক্ট:** ইনকগনিটোতে সাজেশন সম্পূর্ণ বন্ধ রাখলে বাংলা ইউজাররা Casual-Roman (`amra→আমরা`) হারাতেন। `includePersonalMemory = false` রেখে স্ট্যাটিক লেক্সিকন চালু রাখায় কোনো পার্সোনাল ডেটা লিক বা সেভ হয় না, আবার বাংলা টাইপিংও স্বাভাবিক থাকে।
- **(ঘ) ভেরিফিকেশন টেস্ট:** `EditorSecurityGuardTest`, `IncognitoAndPrefixRankingTest`, ও Robolectric `KothaKeyImeServiceRegressionTest` (Incognito-তে `ami` → `আমি` + `বাং↔EN` সুইচ, Password-এ `ami` → `ami`)।

### 3) Suggestion Bar কনট্রাস্ট (`বাং করি`), Hide Arrow (`v`), ও আরামদায়ক কিবোর্ড সাইজ
- **(ক) বর্তমান অবস্থা ও রুট-কজ:** ডার্ক/কাস্টম অ্যাকসেন্ট কালার সরাসরি translucent chip fill-এর ওপর আঁকায় `বাং করি` চিপ `<3:1` কনট্রাস্টে অস্পষ্ট হতো; সিস্টেম নেভিগেশন বারের সাথে নিচের প্যাডিং কম ছিল; ডিফল্ট কী-হাইট (`52dp`) ও ফন্ট (`20sp`) তুলনামূলক ছোট ছিল।
- **(খ) বেস্ট ইঞ্জিনিয়ারিং অ্যাপ্রোচ:** `ThemeContrastHelper` (WCAG 2.1 sRGB `>= 4.5:1` auto-lift/darken over blended fill) সব ৬টি প্রিসেট ও স্টুডিও সোয়াচে প্রয়োগ; IME উইন্ডো `navigationBarColor` ও `isAppearanceLightNavigationBars` সিঙ্ক + `navigationBars() | displayCutout()` এর ওপর `+8dp` বটম ক্লিয়ারেন্স + `46–48dp` ইন-কিবোর্ড `Hide (⌄)` বাটন; ডিফল্ট রো-হাইট `57dp`/`42dp`, টুলবার `44dp`/`36dp`, ফন্ট `22.5sp`, এবং Height Slider `85%–150%`।
- **(গ) বিকল্পের তুলনা ও সম্ভাব্য সাইড-ইফেক্ট:** প্রতিটি থিমে আলাদা হার্ডকোডেড চিপ কালার দিলে Material You বা কাস্টম স্টুডিও কালারে আবার ভেঙে যাবে; ডায়নামিক WCAG সলভার সব কম্বিনেশনে গাণিতিকভাবে গ্যারান্টি দেয়। বড় ডিফল্ট হাইট Landscape-এ স্ক্রিন ঢেকে ফেলতে পারে বলে Landscape ক্যাপ `248dp` লক করা হয়েছে।
- **(ঘ) ভেরিফিকেশন টেস্ট:** `ThemeContrastHelperTest` (সব ৬ প্রিসেট × সব ৪৯ স্টুডিও কম্বিনেশন `>= 4.5:1`), `KeyboardConfigTest` (`0.85f..1.50f`), এবং ১৬ KB AVD Portrait/Landscape/`fontScale=1.4`/Compact `720x1520` ভিজ্যুয়াল স্ক্রিনশট।

### 4) শর্টকাট টুলবার (`>`), Help (`?`), IME Switcher ও `VoiceBridgeActivity`
- **(ক) বর্তমান অবস্থা ও রুট-কজ:** টাইপ করার সময় সাজেশন চিপ পুরো টপ স্ট্রিপ ঢেকে দেওয়ায় Copy/Cut/Paste/Tools পৌঁছানো যেত না; ইন-কিবোর্ড Help ও Spacebar long-press IME Switcher ছিল না। `VoiceBridgeActivity` ইতিমধ্যে `taskAffinity=""`, `excludeFromRecents="true"`, `noHistory="true"`, `launchMode="standard"`, ও `onSaveInstanceState` রোটেশন গার্ডসহ হার্ডেন্ড।
- **(খ) বেস্ট ইঞ্জিনিয়ারিং অ্যাপ্রোচ:** টাইপিং অবস্থায় সাজেশন স্ট্রিপের বাম পাশে `46dp` **`>`** বাটন (ট্যাপেই `ToolsPanelView`: Select All, Cut, Copy, Paste, Undo, Clipboard, Emoji, Juktakkhor, Snippets, `১২৩/123`, Voice, Switch IME `🌐`, Help `?`, Settings `⚙`, Hide `⌄`); idle টুলবারে `⚙`-এর পাশেই `?` Help; Spacebar long-press (`520ms`, কার্সর স্লাইডে অটো-ক্যান্সেল) → নিরাপদ `InputMethodManager.showInputMethodPicker()`।
- **(গ) বিকল্পের তুলনা ও সম্ভাব্য সাইড-ইফেক্ট:** দ্বিতীয় সারি টুলবার যোগ করলে কিবোর্ডের উচ্চতা বেড়ে যেত; স্থির উচ্চতার বাম `>` বাটন + অলস-লোডেড `ToolsPanelView` জিরো হাইট-জাম্প ও জিরো আইডল র‍্যাম নিশ্চিত করে।
- **(ঘ) ভেরিফিকেশন টেস্ট:** `SafeInputConnectionEditTest`, `ImePanelAndVoiceTest`, `VoiceBridgeActivityTest`, এবং এমুলেটর E2E-তে `>` → `ToolsPanelView` ও `?` → `HelpPanelView` + Predictive Back।

### 5) Room স্কিমা আপগ্রেড নিরাপত্তা (`v0.3.0-alpha.1` → `v0.4.0-alpha.1` → `dev`)
- **(ক) বর্তমান অবস্থা ও রুট-কজ:** `git show` যাচাইয়ে প্রমাণিত: `v0.3.0-alpha.1`-এ শুধু `1.json` (`201b69fc4e9b5c5de37938bfa8f1908a`) ছিল; `v0.4.0-alpha.1` ও বর্তমান `dev`-এ `1.json` অপরিবর্তিত (`201b69fc...`) এবং `2.json` অভিন্ন (`0fef69ded6150b0f65a03e1b7f156ad8`)—অর্থাৎ `version = 2`-এর নিচে কোনো স্কিমা ড্রিফট নেই। `fallbackToDestructiveMigration()` সম্পূর্ণ অনুপস্থিত।
- **(খ) বেস্ট ইঞ্জিনিয়ারিং অ্যাপ্রোচ:** `1.json` ও `2.json` অক্ষত রাখা এবং `MIGRATION_1_2` বহাল রাখা (নতুন কলাম/টেবিল এলেই কেবল `3.json` + `MIGRATION_2_3` যোগ হবে)।
- **(গ) বিকল্পের তুলনা ও সম্ভাব্য সাইড-ইফেক্ট:** অপ্রয়োজনে খালি `MIGRATION_2_3` বানালে জটিলতা বাড়ে; ড্রিফট শূন্য থাকায় `v2` লক রাখাই ক্লিন ও নিরাপদ।
- **(ঘ) ভেরিফিকেশন টেস্ট:** রিয়েল Android Native SQLite-এ `KothaKeyDatabaseMigrationTest` (`v1→v2` সব রো ও ডিফল্ট কলাম অক্ষুণ্ণ + identityHash যাচাই)।

### 6) টেস্ট গভীরতা (Real Direct Boot & Real SQLite Migration)
- **(ক) বর্তমান অবস্থা ও রুট-কজ:** পূর্বে `ContextWrapper(null)` ও `Proxy` মক ছিল; এখন `DirectBootGuardTest` আসল Robolectric `ShadowUserManager.setUserUnlocked(false/true)` ও `KothaKeyDatabaseMigrationTest` আসল `@SQLiteMode(NATIVE)` SQLite ইঞ্জিনে চলছে।
- **(খ) বেস্ট ইঞ্জিনিয়ারিং অ্যাপ্রোচ:** কোনো ফ্ল্যাকি বা ডামি মক না রেখে Robolectric Native SQLite + `ShadowUserManager` + আসল `KothaKeyInputMethodService` + `BaseInputConnection` লাইফসাইকেল টেস্ট বজায় রাখা ও প্রসারিত করা।
- **(গ) বিকল্পের তুলনা ও সম্ভাব্য সাইড-ইফেক্ট:** শুধু `androidTest` এমুলেটর-নির্ভর হলে CI ধীর ও অস্থিতিশীল হয়; Robolectric JVM টেস্ট প্রতিটি বিল্ড/CI-তে সেকেন্ডেই রিয়েল Android ফ্রেমওয়ার্ক যাচাই করে, আর ১৬ KB AVD E2E রানটাইম রেন্ডারিং যাচাই করে।
- **(ঘ) ভেরিফিকেশন টেস্ট:** `./gradlew testDebugUnitTest test` এ সব Robolectric Direct Boot, SQLite Migration, VoiceBridge ও IME Service টেস্ট `0` ফেইলিওর।

### 7) Standalone R8 RAM, Frame Timing (`gfxinfo`), Repo Cleanliness & CI Diff
- **(ক) বর্তমান অবস্থা ও রুট-কজ:** `KothaKeyCanvasView.onDraw()`-এ জিরো `Paint`/`RectF` অ্যালোকেশন ও প্রি-কম্পিউটেড ফন্ট বেসলাইন অফসেট রয়েছে; `onTrimMemory()` সব lazy sub-panel ও ইমোজি ক্যাশ মুক্ত করে। রুট ডিরেক্টরি সম্পূর্ণ ক্লিন (`run_p4_e2e.ps1` নেই, E2E স্ক্রিপ্ট `scripts/e2e/run_kothakey_e2e.ps1`-এ এবং `output/` গিটইগনোরড)। `git diff v0.3.0-alpha.1..dev -- .github/workflows/release-android.yml` প্রমাণ করে CI কেবল আরও কঠোর হয়েছে (KMP purity, Room `fallbackToDestructiveMigration` ban, Debug+Release zero-permission audit, Debug+Release 16 KB `zipalign`, R8 AAB বিল্ড)।
- **(খ) বেস্ট ইঞ্জিনিয়ারিং অ্যাপ্রোচ:** সর্বশেষ এডিটের পর R8-minified non-debuggable `app-benchmark.apk`-এ `am force-stop` দিয়ে Standalone `dumpsys meminfo` ও `dumpsys gfxinfo framestats` (janky frames %, p50/p90/p95/p99) মাপা।
- **(গ) বিকল্পের তুলনা ও সম্ভাব্য সাইড-ইফেক্ট:** Debug বিল্ডে মাপা PSS ২০–৩৫ MB বেশি দেখায় (ART debug + Compose tooling); non-debuggable R8 `benchmark` বিল্ড প্রকৃত Play Store পারফরম্যান্স দেখায়।
- **(ঘ) ভেরিফিকেশন টেস্ট:** `scripts/e2e/run_kothakey_e2e.ps1` প্রতি রান শেষে `commit SHA`, `APK SHA-256`, Idle/Active PSS, `gfxinfo` পার্সেন্টাইল ও `0` KothaKey logcat error প্রিন্ট করে।

