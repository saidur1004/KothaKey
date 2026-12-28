# KothaKey — Project Progress & Handoff Log

> Always update this file before pushing to GitHub so any developer or AI agent on another device can resume immediately.

## Snapshot

- **Project:** KothaKey (`io.github.saidur1004.kothakey`)
- **Local Path:** `D:\NativeAppProjects\KothaKey`
- **Remote:** `https://github.com/saidur1004/KothaKey.git` (Public, Proprietary `LICENSE`)
- **Current Version / Milestone Tag:** `0.4.1-alpha03` (`versionCode = 8`, monotonic upgrade over `v0.4.1-alpha.2` `versionCode = 7`) / Pre-release tag **`v0.4.1-alpha.3`** (on `dev`)
- **Current Phase:** **v0.4.1-alpha.3 Complete & Live-Picker Verified on `dev`** (Fixed OEM Keyboard Settings & Switch Keyboard discovery + `"KothaKey"` / `"Bangla Phonetic & English"` picker verified on Android 16 emulator alongside Gboard) → awaiting user's physical-phone sign-off before merging `dev` → `main`

## IME Discovery & Choose Input Method Picker Fix (`v0.4.1-alpha.3`)
- **Root Causes Diagnosed via Live Android 16 `dumpsys input_method`:**
  1. In `v0.4.1-alpha.2`, setting `android:overridesImplicitlyEnabledSubtype="true"` on a single `bn_BD` subtype caused AOSP `InputMethodSubtypeSwitchingController` to set `mSubtypeName = null`, hiding/dropping KothaKey from OEM Switch Keyboard lists on `en_US` phones.
  2. Setting literal `android:label="KothaKey"` (`labelRes = 0`) on `<service>` broke OEM Keyboard Settings filters that expect a standard `@string` `labelRes` (whereas Gboard omits `android:label` on `<service>` and inherits `<application android:label="@string/app_name">`).
  3. Tapping `Switch Keyboard` before enabling KothaKey in Step 1 showed a picker containing only Gboard, and returning from the system picker dialog did not trigger `ON_RESUME`.
- **Permanent Fix (Verified Live on Android 16 Emulator `fix_02_choose_input_method.png`):**
  1. Removed `android:label` override on `<service>` in `ime-service/src/main/AndroidManifest.xml` (identical to Gboard `LatinIME`: inherits `<application android:label="@string/app_name">` = `"KothaKey"` / `"কথাকী (KothaKey)"` with non-zero `labelRes` and zero library string ID shift).
  2. Removed `overridesImplicitlyEnabledSubtype="true"` in `method.xml` and declared BOTH `en_US` (`"Bangla Phonetic & English"`, `subtypeId=1263815425`) and `bn_BD` (`"Bangla (Phonetic)"`, `subtypeId=1263815426`) with `isAsciiCapable="true"` + `keep.xml` protection.
  3. In `MainActivity.kt`, auto-route `Switch Keyboard` to `ACTION_INPUT_METHOD_SETTINGS` if KothaKey is not yet enabled, and refresh `isImeEnabled`/`isImeSelected` immediately in `onWindowFocusChanged`.
  4. **Verified on Android 16 Emulator:** `ImeSubtypeListItem{mImeName=KothaKey mSubtypeName=Bangla Phonetic & English}` displayed directly below `Gboard / English (US)` in the real system Keyboard picker!
- **Branches:** Strictly 2 branches — `main` (approved Phase 4 + all 7 risk fixes `897f9e9`) and `dev` (Phase 5 RC + `v0.4.1-alpha.1` fixes)

## v0.4.1-alpha.1 — Real-Phone Bugfixes, New HD App Icon & UX Upgrades (on `dev` ONLY)
1. **New HD Brand App Icon & Cleanup:** Cropped and resampled `appIconUncoughyt.png` into `74.8 KB` of optimized WebP Adaptive Icons (`ic_launcher` + `ic_launcher_round` full-bleed royal-cobalt background + 59% safe-zone foreground), legacy `mdpi`–`xxxhdpi` mipmaps, Android 13+ monochrome vector (`ic_launcher_monochrome`), Splash & Companion App header logo (`ic_kothakey_logo`), and `store_assets/play_store_icon_512.png` (512×512 full-bleed). Removed legacy unused vectors and deleted `appIconUncoughyt.png` after visual verification (never tracked in Git).
2. **Critical Bug #1 Fix (WhatsApp `Ki kori` Send Composing Resurface):** Removed stale `rawWordBuffer` re-injection on `onStartInput` / `onStartInputView(restarting = true)` and added `ComposingSyncGuard` + `SafeInputConnection.getTextBeforeCursor(4)` so host Send/clear (`candidates=-1,-1`, `sel=0,0`, empty text) ALWAYS clears internal buffers without touching or re-inserting into the cleared message box. Verified via real Robolectric `KothaKeyImeServiceRegressionTest` reproducing `Ki kori` → Send/clear → next character.
3. **Bug #2 Fix (Incognito Mode Bangla Unlock):** Split `EditorSecurityGuard.EditorPolicy` into `isPasswordField` vs `isIncognitoField` (`IME_FLAG_NO_PERSONALIZED_LEARNING`). Regular Incognito text fields now keep Bangla Phonetic, `বাং ↔ EN` switch, and static offline suggestions (`includePersonalMemory = false`) enabled with `"Incognito • Learning Off"`, while keeping personal memory learning/boosts, clipboard, snippets, recent emojis, voice, and per-app language persistence strictly OFF. Password/PIN fields remain locked to English ASCII (`"Incognito • English Only"`).
4. **Bug #3 Fix (WCAG 2.1 Suggestion Contrast & Bottom Dismiss Arrow):** Added `ThemeContrastHelper` (WCAG 2.1 sRGB contrast `>= 4.5:1`) guaranteeing crisp readable `বাং করি` / toggle / suggestion chips across all 6 presets + all custom Studio swatches. Matched IME window `navigationBarColor` & `isAppearanceLightNavigationBars` to the keyboard palette and added `+8dp` bottom clearance above `navigationBars()` so the bottom key row never crowds Android's system `v` dismiss arrow.
5. **UX Upgrade #5 (Bigger Comfortable Keyboard, Always-Reachable `⊞` Tools, `?` Help Guide & Spacebar IME Switcher):**
   - Increased default key heights (`57dp` portrait / `42dp` landscape rows, `44dp` toolbar), larger crisp fonts (`22.5sp` primary), and widened Height Slider to **`85%–150%`**.
   - Kept a left **`⊞`** (`44dp`) Tools button visible even while typing suggestions; added lazy fixed-height `ToolsPanelView` (`Select All`, `Cut`, `Copy`, `Paste`, `Undo`, `Snippets`, `Switch IME`, `Help`, `Settings`, `Hide ⌄`) and `HelpPanelView` (`?` right beside `⚙` with Bangla Phonetic cheat-sheet & shortcuts).
   - Added **Spacebar Long-Press (`520ms`)** → safe `InputMethodManager.showInputMethodPicker()` (auto-cancelled on cursor swipe) for 1-gesture jump to Gboard or any IME.
   - Polished Suggestion Engine prefix completion & Voice auto-insert spacing.

## v0.4.1-alpha.1 Post-Audit Hardening & Verification Log (2026-12-28)

- **Hardening Delta Added After Deep Audit:**
  - Added `onFinishInput()` buffer reset + sub-frame race guard in `onCommitText()` (checks `getTextBeforeCursor(1)` before appending to `rawWordBuffer`, blocking ghost text even if host clears EditText before `onUpdateSelection` arrives), verified by 4-case Robolectric `KothaKeyImeServiceRegressionTest` (Send+`restartInput`, Send+selection-only, `onFinishInput`, sub-frame race).
  - Upgraded typing suggestion-strip left expand toggle to `46dp` **`>`** button opening the full **15-tile `ToolsPanelView`** (`Select All`, `Cut`, `Copy`, `Paste`, `Undo`, `Clipboard`, `Emoji`, `যুক্ত Conjuncts`, `Snippets`, `১২৩/123`, `Voice`, `Switch IME 🌐`, `Help ?`, `Settings ⚙`, `Hide ⌄`) plus `46dp` header `⌄ Hide`.
  - Documented complete 4-part Audit → Best Plan for all 7 areas in `RESEARCH_NOTES.md` (Section 7).

| Metric | Debug Build (`app-debug.apk`) | R8 Release / Benchmark (`app-release` / `app-benchmark`) |
| :--- | :--- | :--- |
| **Tested Benchmark APK SHA-256** | — | `DD663BE1FF39CF110E6B722522634EE661F4E94EBCB0BFE6E571E3B70C3183FD` |
| **APK Size** | `12.81 MB` | **`1.89 MB`** (`1.90 MB` benchmark) |
| **Play Store AAB Size** | — | **`4.27 MB`** (`app-release.aab`) |
| **Standalone IME Idle PSS** *(Companion App force-stopped)* | — | **`30.3 MB`** (`31,031 KB`; Java `5.2 MB`, Native `17.4 MB`) |
| **Standalone IME Active PSS** *(Tools + Help + typing)* | — | **`33.6 MB`** (`34,425 KB`; Java `4.9 MB`, Native `21.5 MB`) |
| **`gfxinfo framestats` (Headless SwiftShader CPU GPU)** | — | `35` frames, p50 `48ms`, p90/p95 `150ms`, p99 `350ms` *(software CPU renderer on AVD; zero `onDraw()` allocations verified)* |
| **16 KB `zipalign -c -P 16 4`** | **PASS** | **PASS** |
| **Merged Manifest Unauthorized Permissions** | **ZERO** | **ZERO** |
| **Unit + Robolectric + Real SQLite Tests** | **88 / 88 PASSED (0 failures)** | **0 lint errors, 0 KMP purity violations** |
| **16 KB AVD Multi-Screen E2E (`KothaKey_Lite_16K`, `PAGESIZE=16384`)** | — | **PASS (`0` KothaKey logcat errors; visually verified 15-tile `ToolsPanelView`, `HelpPanelView`, `>` + WCAG `করি`/`কড়ি`/`EN kori` chips, Spacebar long-press trigger, Compact `720x1520 @ 320dpi`, Landscape, Predictive Back `True`; emulator cleanly killed, `5.35 GB` RAM free)** |

## Future Optional AI Architecture Plan Locked (`AI_ROADMAP.md` — 2026-12-28)
- Locked comprehensive Zero-Internet-safe AI Architecture & ADR in `AI_ROADMAP.md`, synced across `PROJECT_ROADMAP.md`, `ARCHITECTURE.md`, `PRIVACY_AND_SECURITY.md`, and `TESTING_CHECKLIST.md`.
- **Decision (ADR-001):** Core KothaKey APK (`io.github.saidur1004.kothakey`) stays **permanently Zero-`INTERNET`, Zero-`RECORD_AUDIO`, Zero-AI-SDK**. Future Phase 6A–6C AI capabilities plug in via a separate, signature-verified optional AI Companion Add-on APK (Option A) supporting On-Device Local First (Option B: AICore/quantized with RAM/disk/battery gates) + Optional User BYO Key strictly inside the Add-on (Option C).
- Added zero-dependency KMP `commonMain`-clean contract (`AiAssistantContract.kt` + `AiSafetyPolicy` + `NoOpAiAssistantProvider`) and unit tests (`AiContractTest.kt`) in `:engine-suggestions` with **zero** network libraries or permissions.

## Step 1 — 7-Risk Hardening Completed & Synced to `main` (`897f9e9`)
1. **Room Schema & Real SQLite Migration (`v1 → v2`):** Verified `v0.3.0-alpha.1` (`1.json`) had zero drift; upgraded `KothaKeyDatabaseMigrationTest` to real Android Native SQLite (`@SQLiteMode(NATIVE)`), proving `user_words`, `clipboard_clips`, and `quick_snippets` survive `MIGRATION_1_2` with zero destructive fallback.
2. **Post-Edit Multi-Screen E2E (`KothaKeyImeHostView`):** Verified pixel-identical fixed height (including Emoji Search) across Portrait, Landscape, `fontScale=1.4`, and Compact `720x1520 @ 320dpi`.
3. **`VoiceBridgeActivity` Hardening:** Added `taskAffinity=""`, `launchMode="standard"`, `configChanges`, `onSaveInstanceState` rotation guard, `ActivityNotFoundException`/`SecurityException` guards, and real Robolectric `VoiceBridgeActivityTest`.
4. **Real Robolectric Direct Boot Test:** Upgraded `DirectBootGuardTest` to `ShadowUserManager.setUserUnlocked(false/true)` across all 5 repositories.
5. **R8 Non-Debuggable Standalone IME RAM & Zero-Alloc Canvas:** Pre-computed `KothaKeyCanvasView` typography baseline offsets; hardened `proguard-rules.pro`; verified **33.5 MB Idle / 39.3 MB Active PSS** in R8 release mode (single-process retained).
6. **Clean-Room `KKLX` Lexicon & 560+ Emoji Scaling:** Compiled `ime-service/src/main/assets/kothakey_lexicon.kklx` (`3,022` clean-room entries: `2,097` Bangla + `925` English in `53.5 KB`, loads `<50ms` async on `Dispatchers.IO`) + expanded `OfflineEmojiCatalog` to **560+ bilingual emojis** with `Paint.hasGlyph()` anti-tofu filter.
7. **Repo Cleanliness & CI Hardening:** Organized E2E script in `scripts/e2e/run_kothakey_e2e.ps1` (outputs gitignored); upgraded `.github/workflows/release-android.yml` to build & audit BOTH Debug & R8 Release APK/AAB, Zero-Permissions, Room safety, and 16 KB `zipalign`.

## Step 2 — Phase 5 Play Store RC Features (on `dev` ONLY)
- **Premium Theme Studio + Material You (`API 31+`):** `DynamicThemeResolver` (zero Compose in IME), custom canvas background & accent swatches with automatic WCAG `onAccent` luminance, key borders on/off, key opacity (`65%–100%`), key gap (`2.5–8dp`), corner radius (`0–22dp`), Bangla/English optical font balance (`85%–125%`), and real-time interactive mini keyboard preview in `:app`.
- **3-Step Visual Onboarding Wizard & Full Bilingual i18n:** `res/values/strings.xml` + `res/values-bn/strings.xml` + instant `EN ↔ বাংলা` switcher pill + Zero-Internet Trust UX badge.
- **Android 13+ Monochrome Themed App Icon & SplashScreen API:** `ic_launcher_monochrome.xml` + `androidx.core:core-splashscreen:1.0.1` (`Theme.KothaKey.Splash`).
- **Per-App Language Memory:** Lightweight Direct-Boot-safe `PerAppLanguageRepository` (capped at 60 packages, `@Volatile` map, disabled in Password/Incognito fields).
- **Cloud-Free Local JSON Backup & Restore (Android SAF):** Zero storage permissions (`CreateDocument` / `OpenDocument`), KMP-portable `formatVersion = 1` JSON exporting Settings + Personal Spelling Memory + Quick Snippets (Clipboard excluded by design; `<= 2 MB` + malformed JSON + version guards).
- **Play Store & KMP Handoff Package:** `docs/privacy-policy.html`, `PRIVACY_POLICY.md`, `PLAY_STORE_LISTING.md`, `PLAY_STORE_RELEASE_GUIDE.md`, and `KMP_NEXT_STAGE.md`.

## Debug vs R8 Release Comparison (Phase 5 Final Post-Edit Audit — 2026-12-27)

| Metric | Debug Build (`app-debug.apk`) | R8 Release / Benchmark (`app-release` / `app-benchmark`) |
| :--- | :--- | :--- |
| **APK Size** | `12.60 MB` | **`1.82 MB`** (`1.83 MB` benchmark) — **85.6% smaller!** |
| **Play Store AAB Size** | — | **`4.17 MB`** (`app-release.aab`) |
| **Standalone IME Idle PSS** *(Companion App dead)* | `65.7–76.2 MB` (Java `11.2 MB`) | **`33.5 MB`** (`34,329 KB`; Java `6.3 MB`, Native `18.0 MB`) |
| **Standalone IME Active PSS** *(All 4 panels + 560 emojis + 3k KKLX)* | `83.4 MB` (Java `12.0 MB`) | **`39.3 MB`** (`40,227 KB`; Java `6.2 MB`, Native `24.9 MB`) |
| **16 KB `zipalign -c -P 16 -v 4`** | **PASS (exit 0)** | **PASS (exit 0)** |
| **Merged Manifest Unauthorized Permissions** | **ZERO** | **ZERO** |

## Final Post-Edit Verification Log

- **Tested Benchmark APK SHA-256:** `48E00BAFDF16A7AFBF94FC42BC061F2142085E156D2D46251DF02922239F147D`
- **Gradle (`testDebugUnitTest test lint assembleDebug assembleRelease assembleBenchmark bundleRelease --no-daemon`):** **BUILD SUCCESSFUL** — **74 / 74 unit/Robolectric/SQLite tests passed (`0` failures)**, **0 lint errors**.
- **Multi-Screen 16 KB AVD E2E (`KothaKey_Lite_16K`, `PAGESIZE=16384`):**
  - Visually verified: Portrait Toolbar, Juktakkhor (`ক্ষ` insert), Predictive Back (`IME_STILL_SHOWN_AFTER_JUKTAKKHOR_BACK=True`), 560+ Emoji Picker, Fixed-Height Emoji Search, Clipboard, Large `fontScale=1.4`, Compact `720x1520 @ 320dpi`, Landscape (`১–০` + cutout insets), 3-Step Onboarding Wizard, Theme Studio Live Preview, Instant `বাংলা` UI Localization, and Vault Local JSON Backup.
  - `logcat`: **0 KothaKey crashes/ANRs/BadTokenException/WindowLeaked**.
  - Emulator cleanly shut down after test (`6.97 GB` RAM free).
- **KMP Purity Audit:** **PASS** — `0` `java.*`/`android.*` imports in `:engine-phonetic` & `:engine-suggestions`.

## Next Step

1. User downloads `v0.5.0-rc.1` on a real Android phone for final sanity check and approves merging `dev` → `main`.
2. User generates local upload keystore (outside repo), enables GitHub Pages `/docs` for Privacy Policy, builds signed `bundleRelease`, and launches Google Play Closed Testing (12+ testers, 14 days).
3. After Android `v1.0` Play Store release, begin Windows TSF (`mingwX64`) & macOS IMK (`XCFramework`) per `KMP_NEXT_STAGE.md`.
