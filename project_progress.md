# KothaKey — Project Progress & Handoff Log

> Always update this file before pushing to GitHub so any developer or AI agent on another device can resume immediately.

## Snapshot

- **Project:** KothaKey (`io.github.saidur1004.kothakey`)
- **Local Path:** `D:\NativeAppProjects\KothaKey`
- **Remote:** `https://github.com/saidur1004/KothaKey.git` (Public, Proprietary `LICENSE`)
- **Current Version / Milestone Tag:** `0.4.1-alpha04` (`versionCode = 9`) — Redesign Prompt 6 (`05_dialogs saved Screen/` Unified Dialogs) complete on `dev` (`main` untouched at `6ccc2d5`)
- **Current Phase:** **UI Redesign Prompt 6 (All Companion App Dialogs Unified & Redesigned) Complete & Live-AVD Verified on `dev`** (`128 / 128` tests passing, `0` lint errors, `0` warnings in modified code, `0` KothaKey logcat errors across 8 live dialog states including live KothaKey IME open & Back dismiss) → ready for Final QA & Release Build

## Companion App Redesign — Prompt 6: Unified Dialogs (`05_dialogs saved Screen/`) (on `dev` ONLY)
1. **Unified Modal Library ([KothaKeyDialogs.kt](file:///D:/NativeAppProjects/KothaKey/app/src/main/kotlin/io/github/saidur1004/kothakey/ui/components/KothaKeyDialogs.kt)):**
   - **`KothaKeyConfirmDialog` (`image 11/12` 1:1 parity):** `24.dp` rounded tonal surface, `46.dp` circular soft-red Trash Canvas vector icon badge, localized title & dynamic counts, WCAG AA `#DC2626` filled Danger Red button across Light & Dark (`>= 5.05:1`), Outlined Cancel pill, scroll-safe + Back/outside dismiss. Covers Clear Clipboard, Clear Learned Words, Delete single snippet/word, Clear Emoji History, Clear All Local Data, and **Restore Backup overwrite confirm** (`KothaKeyDialogIcon.RESTORE`).
   - **`KothaKeyQuickSnippetDialog`:** Tonal input wells (`surfaceMuted`), `imePadding()` + `verticalScroll` keeping Save & Cancel reachable even when KothaKey IME is open, empty & max-length (`40` title / `300` content) inline validation with localized counters (`০/৪০`, `০/৩০০`), `ImeAction.Next`, and optional `Pin to top` checkbox.
   - **`KothaKeyVoicePackHelpDialog`:** Circular Mic icon badge, localized steps (`১/২` for `bn-BD`/`bn-IN`/`en-US` + offline speech pack download), honest Zero-`INTERNET`/Zero-`RECORD_AUDIO` privacy callout, and safe `Boolean` Settings Intent fallback (`ACTION_VOICE_INPUT_SETTINGS → ACTION_INPUT_METHOD_SETTINGS → ACTION_SETTINGS` + inline manual guidance if unavailable). Wired in both Screen 3 (`Typing`) and Screen 4 (`Saved`).
   - **`KothaKeyAboutPrivacyDialog`:** Triggered from tappable header `✓ Offline` / `✓ অফলাইন` pill on every tab; circular Shield-Check badge, version pill (`BuildConfig.VERSION_NAME`), and 4 privacy guarantees.
2. **Verification (`KothaKey_Lite_16K` + Gradle):** `128 / 128` tests PASS ([KothaKeyDialogsTest.kt](file:///D:/NativeAppProjects/KothaKey/app/src/test/kotlin/io/github/saidur1004/kothakey/ui/components/KothaKeyDialogsTest.kt) adds 5 Compose tests covering Confirm/Cancel, empty & over-length validation, `360×360dp` keyboard-open + `fontScale 1.3`, Voice Settings fallback, and About/Privacy); visually verified 8 live AVD states (BN Light/Dark Trash Confirm, Restore Overwrite Confirm, Add Quick Message empty validation with live KothaKey IME open, Offline Voice Pack Help, About & Privacy, EN Light Confirm, BN Dark `fontScale 1.3` + Back dismiss) with **`0` KothaKey logcat errors**; emulator cleanly killed (`8.03 GB` free RAM).

## Companion App Redesign — Prompt 5: Screen 4 (`Saved` / `সেভ করা`) & Modals (on `dev` ONLY)
1. **5 Flat Tonal Cards + Modals (`SavedScreen.kt`):**
   - **Quick Messages:** Locale-aware counter (`কুইক মেসেজ (০)` / `Quick messages (0)`), `+ নতুন যোগ করুন` pill opening `QuickSnippetEditorDialog` (Add & Edit), clean empty-state card, and populated items with `Pin/Unpin`, `Edit`, and `Delete` (all wired to `SnippetRepository`).
   - **Backup & Restore:** Equal tonal tiles with semantic Compose Canvas Export-Up (`↑`) & Import-Down (`↓`) icons (correcting the inverted AI mockup arrows), Android SAF `.json` (Clipboard excluded), plus `LocalJsonBackupManager` unit tests verifying corrupted/unknown `appThemeMode`, `themeId`, `keyShapeStyle`, extra keys, and missing fields safely fall back to `SYSTEM` / defaults.
   - **Voice Typing & Privacy:** Real DataStore-backed `voiceTypingEnabled` & `personalLearningEnabled` switches wired directly into `KothaKeyInputMethodService` (no fake toggles), honest Zero-`INTERNET`/Zero-`RECORD_AUDIO` copy + tappable `Offline Bangla & English speech pack guide` modal (`ACTION_VOICE_INPUT_SETTINGS`), and `Password & incognito guard` (`সুরক্ষিত`/`Protected`) clearly distinguishing Password lock vs. regular Incognito Bangla support.
   - **Clear Local Data (2×2 Grid) & Paginated Learned Words:** 100% consistent active-locale digits (`০টি আইটেম`, `০টি শব্দ`, `২৮টি`, `২০৫টি`), soft-red danger tile `সব ডেটা মুছুন` with Compose Canvas trash icon, 15-item initial pagination (`আরও দেখুন` / `কম দেখুন`) safe for 200+ learned words with zero hardcoded scroll captions, and every destructive action routed through `KothaKeyConfirmDialog`.
2. **Legacy Vault Removal & Light Status-Bar Contrast Fix (`MainActivity.kt`):** Removed all remaining legacy Vault composables and old `AlertDialog` from `MainActivity.kt`, and added explicit `WindowCompat.getInsetsController` light/dark status-bar & nav-bar icon sync after `installSplashScreen()` (caught during live AVD visual inspection!).
3. **Verification (`KothaKey_Lite_16K` + Gradle):** `123 / 123` tests PASS ([SavedScreenTest.kt](file:///D:/NativeAppProjects/KothaKey/app/src/test/kotlin/io/github/saidur1004/kothakey/ui/screens/SavedScreenTest.kt) + malformed backup fallback tests in `Phase5FeaturesTest.kt`); visually verified all 12 live states (EN Light empty top/bottom, Add modal, Populated + Pin, `KothaKeyConfirmDialog` Delete, BN Dark top/bottom, Voice Pack Guide modal, `fontScale 1.3` top/bottom, Landscape, `sw600dp` Tablet 2-column) with **`0` KothaKey logcat errors**; emulator cleanly killed (`8.19 GB` free RAM).

## Companion App Redesign — Prompt 4: Screen 3 (`Typing` / `সেটিংস`) (on `dev` ONLY)
1. **4 Grouped Tonal Cards (`TypingScreen.kt`):** Organized all 14 existing controls cleanly into `Typing & Input` (6 switches), `Feedback & Sounds` (2 switches), `Clipboard & Privacy` (2 switches + localized 3-pill Auto-Expire), and `Voice & Layout` (3 Voice Language chips + System Voice & Offline Pack settings link + 4 Key Shape Style chips + true proportional `85%–150%` Keyboard Height slider).
2. **Overflow, Accessibility & Single-Language Guards:** Zero `/` bilingual headers, consistent locale-aware digits (`৬০টি`, `৮ KB`, `৪–৮`, `১ ঘণ্টা / ২৪ ঘণ্টা / ৩ দিন`, `৮৫% / ১০০% / ১৫০%`), `FlowRow` chip groups safe at `360dp` + `fontScale 1.3–1.5`, `>= 52dp` switch touch targets, and `activeTab` upgraded to `rememberSaveable` so rotation preserves the active tab.
3. **Verification (`KothaKey_Lite_16K` + Gradle):** `119 / 119` tests PASS ([TypingScreenTest.kt](file:///D:/NativeAppProjects/KothaKey/app/src/test/kotlin/io/github/saidur1004/kothakey/ui/screens/TypingScreenTest.kt) + DataStore persistence & height-bounds test in `Phase5FeaturesTest.kt`); visually verified Light/Dark top & scrolled bottom, EN/BN, `fontScale 1.3`, `sw600dp` Tablet 2-column, and live KothaKey Canvas IME update (`Number Row OFF + Pill shape`) with **`0` logcat errors**; emulator cleanly killed (`5.96 GB` free RAM).

## Companion App Redesign — Prompt 3: Screen 2 (`Themes` / `থিম`) (on `dev` ONLY)
1. **Decoupled App Appearance vs. Keyboard Theme (`ThemesScreen.kt`):** Added a dedicated top `অ্যাপের লুক` / `App appearance` card (`System | Light | Dark` segmented control wired directly to `appThemeMode`) cleanly separated from `কিবোর্ডের থিম` / `Keyboard theme` studio + `Reset` action.
2. **All 6 Keyboard Theme Presets + 1:1 Live 10-Key Preview:** Horizontal `MiniKeyboardCanvas` carousel for `Light`, `Dark`, `OLED`, `Soft Slate`, `Heritage`, and Android 12+ `Material You` (live `DynamicThemeResolver`), plus a full 10-key QWERTY + Bangla key-hints + suggestion strip live preview strictly synced with `:core-design` (`ThemeContrastHelper.ensureReadableTextColor`) and `:ime-service` Canvas rendering.
3. **100% Customization Parity & `Borderless → Rounded` Fix Preserved:** Kept all 7 `studioBackgroundSwatches` & 7 `studioAccentSwatches`, `Key Borders` (`KothaKeySettingSwitchRow` `>= 52dp`, preserving `Borderless → Rounded` restore on toggle ON), `Key Opacity` (`65%–100%`), `Key Spacing` (`2.5–8.0dp`), `Corner Radius` (`0–22dp`), and `Bangla & English Font Balance` (`85%–125%`) with localized Bengali/English digits and zero `/` bilingual slashes.
4. **Verification (`KothaKey_Lite_16K` + Gradle):** `114 / 114` tests PASS ([ThemesScreenTest.kt](file:///D:/NativeAppProjects/KothaKey/app/src/test/kotlin/io/github/saidur1004/kothakey/ui/screens/ThemesScreenTest.kt) adds 4 Compose tests); visually verified Portrait, `sw600dp` Tablet 2-column, Landscape 2-column, `fontScale 1.3`, `Borderless → Key Borders ON → Rounded` (`8dp`), and real KothaKey Canvas IME live sync in Light App + Dark Keyboard mode with **`0` logcat errors**; emulator cleanly killed (`6.67 GB` free RAM).

## Companion App Redesign — Prompt 2: Screen 1 (`Try` / `টাইপ`) (on `dev` ONLY)
1. **Header & Tabs (`MainActivity.kt` + `KothaKeyComponents.kt`):** Wired `KothaKeyAppHeader` (HD `ic_kothakey_logo`, long `কথাকী (KothaKey)` overflow-safe, `Offline` badge, `বাংলা/EN` toggle, compact `System/Light/Dark` cycle button) + `KothaKeySegmentedTabBar` (`Try/টাইপ`, `Themes/থিম`, `Typing/সেটিংস`, `Saved/সেভ করা`) with proportional tab weighting so `"সেভ করা"` never clips/wraps even at `360dp` + `fontScale = 1.5f`.
2. **Card 1 — Smart Collapsible Setup & Smart CTA Guard (`TryScreen.kt`):** Dynamic 3-step stepper (`01/০১`, `02/০২`, `03/০৩`) with live `Pending / Next / Done` badges; when `!isImeEnabled`, `Select KothaKey` renders softly dimmed and routes taps with an inline warning to Android Keyboard Settings (`AvailableVirtualKeyboardActivity`) instead of an empty picker; when `isImeEnabled && isImeSelected`, collapses into a crisp 1-line `KothaKey চালু আছে` + `বদলান` banner.
3. **Card 2 — Try Typing + Scoped In-App Mic (`TryScreen.kt` + `MainActivity.kt`):** Spacious input box with isolated `MainActivity` `ActivityResult` speech launcher (zero collision with IME `PendingVoiceCommit`, clean error/cancel inline status, zero crash), Clear `×`, 3 mode chips (`মেসেজ`/`সার্চ`/`পাসওয়ার্ড` — zero developer labels), and `Quick try` chips (`amra`, `valo`, `hothat`). Caught & fixed a real `CoreTextField` `"Mismatching scroller orientation"` crash on `font_scale` Activity recreation after switching into single-line `Password` mode using `key(inputMode)` + `rememberSaveable` + `StateRestorationTester` regression test.
4. **Card 3 — Keyboard Theme Carousel (`MiniKeyboardCanvas`):** Header `কিবোর্ডের থিম` / `Keyboard theme` + `সব দেখুন ›` → Tab 1 + Compose `Canvas` miniature keyboard previews for all 6 presets (`Light`, `Dark`, `OLED`, `Soft Slate`, `Heritage`, `Material You`) with `নির্বাচিত`/`Selected` badge.
5. **Verification (`KothaKey_Lite_16K` + Gradle):** `110 / 110` tests PASS (`0` failures, `0` lint errors, `0` warnings); visually verified Light Pending, Smart CTA Guard → Android `Keyboard apps` (`KothaKey / Bangla Phonetic & English`), Bangla Light Pending, Collapsed Active Banner + Quick Try + Mic Cancel, live `Switch Keyboard` Picker (`KothaKey` right below Gboard), Dark + Password Mode, `fontScale 1.3`, Landscape 2-column, and `sw600dp` Tablet 2-column with **`0` logcat errors**; emulator cleanly killed (`5.54 GB` free RAM).

## Companion App Redesign — Prompt 1: Design System Foundation (on `dev` ONLY)
1. **Flat Tonal Color System (`:core-design` + `:app`):** Added `AppThemeMode` (`SYSTEM`, `LIGHT`, `DARK`) and `KothaKeyAppColorTokens` (`KothaKeyAppColors.Light` / `Dark`) in `KothaKeyAppColors.kt` (pure raw ARGB Longs, zero Compose dependency, zero harsh `#FFFFFF`/`#000000`, all pairs WCAG 2.1 AA `>= 4.5:1` verified by `KothaKeyAppColorsTest`).
2. **`appThemeMode` Persistence & Edge-to-Edge Sync (`:core-data` + `MainActivity.kt`):** Wired `appThemeMode` into `KeyboardConfig`, `KeyboardPreferencesRepository` (Direct Boot safe), `LocalJsonBackupManager` (round-trip + legacy v1 fallback to `SYSTEM`), and `MainActivity.kt` dynamic `SystemBarStyle` (existing screen layouts untouched).
3. **Bangla-Safe Typography (`KothaKeyTypography.kt`):** Uses Android native `FontFamily.SansSerif` (`Roboto` + `Noto Sans Bengali` on API 26–36, **0 KB APK font bloat**) with generous Bangla-safe line heights and `includeFontPadding = true`.
4. **Shared Reusable Compose Components (`app/src/main/kotlin/.../ui/components/`):** Built `KothaKeyDigitFormatter`, `KothaKeyAppHeader`, `KothaKeySegmentedTabBar`, `KothaKeySectionCard`, `KothaKeySettingSwitchRow` (`>= 52dp`), `KothaKeyStatusPill`, `KothaKeyActionButton`, `KothaKeyConfirmDialog`, and `ResponsiveScreenContainer` (`<600dp` phone / `>=600dp` max `840dp` tablet).
5. **Verification:** `.\gradlew.bat testDebugUnitTest test lint assembleDebug --no-daemon` PASS — **102 / 102 tests passed** (`+10` new tests including Robolectric Compose UI tests at `fontScale = 1.5f`), `0` lint errors, `0` warnings, Debug APK `12.87 MB` (`+172 KB` debug bytecode, `0 KB` font files), `0` unauthorized permissions, `0` KMP/Compose purity violations, `method.xml` / `ime-service/AndroidManifest.xml` / `keep.xml` untouched.

## OEM `On-Screen Keyboard` Visibility & Slot-0 Label Fix (`v0.4.1-alpha.4`)
- **Exact Root Cause Diagnosed via `git diff v0.5.0-rc.1..HEAD` & `aapt2`:**
  1. Both `v0.4.1-alpha.2` (literal `android:label="KothaKey"`) and `v0.4.1-alpha.3` (omitted `android:label` on `<service>`) resulted in **`ServiceInfo.labelRes = 0`**, AND both added non-standard `method.xml` attributes (`subtypeId`, `imeSubtypeExtraValue`, `isAsciiCapable`, `overridesImplicitlyEnabledSubtype`). On ColorOS/Realme/OxygenOS, this caused `KothaKey` to disappear completely from `On-Screen Keyboard` settings (whereas `v0.5.0-rc.1` had a non-zero `@string` `ServiceInfo.labelRes` and minimal `method.xml`, and appeared immediately).
  2. In `v0.5.0-rc.1`, `string/ime_name` had shifted resource IDs during an in-place upgrade into `androidx.core`'s `call_notification_incoming_text` (`"Incoming call"`).
  3. In Companion App `MainActivity.kt`, `v0.4.1-alpha.3` hijacked `Switch Keyboard` into `ACTION_INPUT_METHOD_SETTINGS`, and toggling `Key Borders` ON while `keyShapeStyle == BORDERLESS` had no visible effect.
- **Permanent Fix (`v0.4.1-alpha.4`, `versionCode = 9`):**
  1. **Non-Zero, Shift-Proof Slot-0 IME Label:** Added `android:label="@string/aa_kothakey_ime_name"` on `KothaKeyInputMethodService` and prefixed subtype strings (`aa_kothakey_subtype_bangla`, `aa_kothakey_subtype_bilingual`) in both `values/strings.xml` and `values-bn/strings.xml`, protected by `app/src/main/res/raw/keep.xml`. Verified via `aapt2 dump xmltree` & `aapt2 dump resources` on R8 `app-benchmark.apk`: `KothaKeyInputMethodService` compiles to **`android:label=@0x7f0a0000`** (`slot #0`, permanently before `app_name` and `call_notification_*` — cannot shift on future upgrades!).
  2. **Clean `v0.5.0-rc.1`-Matched `method.xml`:** Removed `subtypeId`, `imeSubtypeExtraValue`, `isAsciiCapable`, and `overridesImplicitlyEnabledSubtype`; kept standard `en_US` (`"Bangla Phonetic & English"`) + `bn_BD` (`"Bangla (Phonetic)"`) with `imeSubtypeMode="keyboard"`.
  3. **Companion App Toggle Fixes (`MainActivity.kt`):** Restored `Switch Keyboard` to directly invoke `imm?.showInputMethodPicker()`, kept `onWindowFocusChanged` live status refresh, and fixed `Key Borders` toggle to automatically switch `BORDERLESS → ROUNDED` when turned ON.
  4. **Verified on Android 16 Emulator (`KothaKey_Lite_16K`) + 92/92 Tests + 16 KB `zipalign`:**
     - `dumpsys input_method`: `labelRes=0x7f0a0000 nonLocalizedLabel=null` and `ImeSubtypeListItem{mImeName=KothaKey mSubtypeName=Bangla Phonetic & English mShowInImeSwitcherMenu=true}` directly below Gboard.
     - `app-benchmark.apk`: `1.92 MB` (`16KB=True`), `app-debug.apk`: `12.71 MB` (`16KB=True`), `app-release-unsigned.apk`: `1.91 MB` (`16KB=True`).
- **Branches:** Strictly 2 branches — `main` (approved Phase 4 + all 7 risk fixes `897f9e9`) and `dev` (Phase 5 RC + `v0.4.1-alpha.1`–`alpha.4` fixes)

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
