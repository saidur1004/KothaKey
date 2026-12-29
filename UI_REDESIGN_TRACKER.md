# KothaKey — Companion App UI/UX Redesign Tracker (`UI_REDESIGN_TRACKER.md`)

> Tracks the screen-by-screen Jetpack Compose redesign of the KothaKey Companion App (`:app`) on branch `dev`.
> **Baseline Locked Before Redesign:** `v0.4.1-alpha.4` (`versionCode = 9`, 92/92 tests passing, 0 lint errors, CI `52365265388` PASS, synced to `main`).

---

## 1. Proposed 4-Tab Navigation Labels (Single-Language Only)

| Tab Index | Legacy Name (EN / BN) | Redesign Mockup | Recommended Clean Labels (EN / BN) | Rationale |
| :---: | :--- | :--- | :--- | :--- |
| **0** | Sandbox / স্যান্ডবক্স | Try / টাইপ করে দেখুন | **Option A (Recommended): `Setup` / `শুরু`** *(or Option B: `Try` / `টাইপ`)* | First-time users land here to **Enable & Select KothaKey** AND try typing. **`Setup` / `শুরু`** clearly signals where to enable/switch the keyboard (especially for non-technical users), while still hosting the `Try Typing` card & Theme preview right below. If you prefer keeping the lighter consumer vibe from the mockup, **`Try` / `টাইপ`** is a crisp 1-word alternative (never multi-word `"টাইপ করে দেখুন"` inside a 4-tab bar!). |
| **1** | Studio / স্টুডিও | Themes / থিম | **`Themes` / `থিম`** | Clear, 1-word, immediately understood by everyday users. |
| **2** | Controls / কন্ট্রোল | Typing / কিবোর্ড সেটিংস | **`Typing` / `টাইপিং`** *(alt: `Settings` / `সেটিংস`)* | Crisp 1-word label that fits cleanly at `fontScale 1.5` without wrapping. |
| **3** | Vault / ভল্ট | Saved / সেভ করা | **`Saved` / `সেভ করা`** | Friendlier than "Vault"; clearly covers Snippets, Backup, Privacy, and Learned Words. |

---

## 2. Widget & Feature Relocation Log (Zero Functionality Lost!)

| Original Feature / Widget | Action in Redesign | New Exact Location | Risk / Notes |
| :--- | :--- | :--- | :--- |
| **Live Typing Sandbox: Classic `EditText`, Compose Multiline, Password Auto-Incognito, Search, Send, IME Action Log** | **Relocated** (AI mockup only showed 1 input box!) | Tab 0 (`Setup` / `Try`) → `Try Typing` card → collapsible **`Advanced Test Fields`** accordion | Keeps everyday screen clean while retaining 100% of QA/IME test inputs |
| **`CompactReadyBanner` & `Finish Setup` button** | **Preserved** | Tab 0 → replaces `OnboardingWizardCard` once `isImeEnabled && isImeSelected && onboardingCompleted` | Instant `IME Settings` + `Switch Keyboard` access |
| **`Bangla / English Font Balance` slider (`85%–125%`)** | **Preserved** (dropped in AI mockup!) | Tab 1 (`Themes`) → `Customization` card below `Corner Radius` | Reflected live in `Live Preview` Bangla chips/hints/spacebar |
| **All 6 Theme Presets + All 7 BG & 7 Accent Swatches** | **Preserved** (mockup showed only 4) | Tab 1 (`Themes`) → horizontal `LazyRow` strips | Zero preset or swatch loss |
| **Inline `Quick Snippets` form (`Label`, `Text`, `Save`)** | **Relocated to Modal** | Tab 3 (`Saved`) → `+ Add New` pill → **`AddSnippetDialog`** (`05_dialogs`) | Cuts vertical clutter; keeps `Pin/Unpin` & `Delete` on list items |
| **`Open System Voice & Offline Pack Settings` button** | **Preserved** (dropped in AI mockup!) | Tab 3 (`Saved`) → `Voice Typing & Privacy` card → tappable `System Voice & Offline Packs` row | Never lose `ACTION_VOICE_INPUT_SETTINGS` launcher |
| **`Personal Word Learning` toggle** | **Upgraded to Real Pref** | Tab 3 (`Saved`) → `Voice Typing & Privacy` card → real `KeyboardConfig.personalLearningEnabled` switch | Zero fake/no-op toggles; respected by `KothaKeyInputMethodService` |
| **`Learned Words` pagination** | **Upgraded** (replaces fake `"নিচে স্ক্রল করুন"` AI caption) | Tab 3 (`Saved`) → `Learned Words` card → real `"Show more (+15)"` button | Real pagination with localized digits (`০–৯` in `bn`) |
| **Companion App `System / Light / Dark` Appearance** | **Added** | `DESIGN_SYSTEM.md` → `KeyboardConfig.appAppearanceMode` (`Typing` card + optional header toggle) | Decouples Companion App chrome from Keyboard Canvas Theme |

---

## 3. Screen-by-Screen Implementation Tracker

| Phase / Prompt | Target Screen / Module | Design Spec (`design_refs/`) | Key Deliverables | Status |
| :--- | :--- | :--- | :--- | :---: |
| **Prep (Current)** | Baseline Lock, Docs & Specs | All 7 `notes.md` + `DESIGN_SYSTEM.md` + `UI_REDESIGN_TRACKER.md` | Zero code changes; `main` synced; `design_refs/` gitignored; full widget audit | **DONE** |
| **Pre-Prompt / Fix** | OEM `On-Screen Keyboard` Real-Phone Visibility | `06_keyboard_ime/notes.md` | Add live `imm.inputMethodList` diagnostic + test Debug vs R8 APK & ColorOS restricted-settings flow | **OPEN (High Priority)** |
| **Prompt 1 (Foundation)** | Design System Foundation (`:core-design`, `:core-data`, `:app`) | `DESIGN_SYSTEM.md`, `00_brand_and_tokens/brand_notes.md` | `KothaKeyAppColors` (WCAG flat tonal Light/Dark, zero `#FFF`/`#000`), `AppThemeMode` (`SYSTEM/LIGHT/DARK`) DataStore + Direct Boot + Backup/Restore + dynamic `SystemBarStyle`, `KothaKeyTypography` (0 KB font bloat), 9 shared Compose components + `KothaKeyDigitFormatter`, 102/102 tests PASS | **DONE** |
| **Prompt 2** | Tab 0 — Try / Setup (`Try` / `টাইপ`) | `01_try_now(Sandbox)/notes.md` | `TryScreen.kt` + Smart collapsible 3-step Setup Card & Smart CTA guard + isolated in-app Mic (`ActivityResult`) + Clear + Message/Search/Password + Quick Try (`amra`/`valo`/`hothat`) + Compose `Canvas` `MiniKeyboardCanvas` carousel + `key(inputMode)`/`rememberSaveable` scroller fix; 110/110 tests + 9-state AVD screenshot/logcat (`0` errors) verified | **DONE** |
| **Prompt 3** | Tab 1 — Theme Studio (`Themes` / `থিম`) | `02_studio(Themes)/notes.md` | `ThemesScreen.kt` + decoupled `App Appearance` (`System \| Light \| Dark`) card + `Keyboard Theme` studio header/`Reset` + 6-preset `MiniKeyboardCanvas` carousel + 1:1 `:core-design`-synced full 10-key live preview + 7 BG / 7 Accent swatches + `Key Borders` (`Borderless→Rounded` preserved) + 4 sliders (Opacity/Spacing/Radius/Bangla-English Font Balance); 114/114 tests + AVD Portrait/Tablet/Landscape/live-IME audit (`0` logcat errors) PASS | **DONE** |
| **Prompt 4** | Tab 2 — Keyboard Settings (`Typing` / `সেটিংস`) | `03_Control(Typing)/notes.md` | `TypingScreen.kt`: 4 grouped `KothaKeySectionCard`s (`Typing & Input`, `Feedback & Sounds`, `Clipboard & Privacy`, `Voice & Layout`), `FlowRow` overflow-safe chips, System Voice & Offline Pack settings link, `>= 52dp` switches, true proportional `85%–150%` height slider + `activeTab` `rememberSaveable`; 119/119 tests + 8-state AVD + live IME (`Number Row OFF + Pill`) verified (`0` logcat errors) | **DONE** |
| **Prompt 5** | Tab 3 — Saved & Privacy Data (`Saved` / `সেভ করা`) + Dialogs | `04_vault(Saved)/notes.md`, `05_dialogs saved Screen/notes.md` | `SavedScreen.kt` (Quick Messages + Add/Edit/Pin/ConfirmDelete modal, Backup & Restore with semantic Export-Up/Import-Down Canvas icons + malformed-enum fallback tests, real DataStore `voiceTypingEnabled` + `personalLearningEnabled` wired into `KothaKeyInputMethodService` + Offline Voice Pack Guide modal, 2×2 Clear Local Data grid with consistent locale digits, 200+ paginated Learned Words, all destructive ops via `KothaKeyConfirmDialog`, `WindowCompat` Light status-bar contrast fix); 123/123 tests + 12-state AVD audit (`0` KothaKey logcat errors) PASS | **DONE** |
| **Prompt 6** | Unified Dialogs (`05_dialogs saved Screen/`) | `05_dialogs saved Screen/notes.md`, `image 11.png`, `image 12.png` | `KothaKeyDialogs.kt`: `KothaKeyConfirmDialog` (`24.dp`, `46.dp` soft-red circular Trash icon badge, `#DC2626` WCAG AA filled button across Light/Dark, Restore overwrite guard), `KothaKeyQuickSnippetDialog` (tonal wells, `imePadding()` + scroll-safe, empty & max-length `40`/`300` validation + localized counters + Pin checkbox), `KothaKeyVoicePackHelpDialog` (steps `১/২`, privacy callout, crash-free Settings Intent fallback wired from both Typing & Saved), `KothaKeyAboutPrivacyDialog` (header `✓ Offline` badge → version & 4 privacy guarantees); 128/128 tests + 8-state AVD (incl. live KothaKey IME open + Back dismiss, `0` logcat errors) PASS | **DONE** |
| **Prompt 7** | Keyboard IME Canvas Redesign, Sub-Panels & Deep Voice Hardening | `:core-design`, `:ime-service` (Zero Compose, zero `onDraw()` allocation) | Harmonized 6 tonal presets (Studio Cobalt Light/Dark, OLED, Soft Slate, Heritage, Material You) with WCAG `>= 5.0:1` `বাং করি`/`EN` chips; `ImeVectorIcons.kt` (27 crisp geometric vectors across Shift/Caps/Backspace/6 Enter actions/Toolbar/`>` Tools/`⌄` Hide & all 6 sub-panels); fixed Android 16 post-theme-change Edge-to-Edge bottom-insets (`OnAttachStateChangeListener` + `getInsetsIgnoringVisibility` + Landscape IME bar floor); hardened `VoiceBridgeActivity` (timeout watchdog, speech error/empty/cancel status), `VoiceInputHelper` (API 26–27 null-token fix + enabled Voice IME subtype lookup) & `PendingVoiceCommitStore`; 131/131 tests + R8 Standalone IME `29.75 MB` Active / `29.89 MB` Idle PSS + 15-state live AVD (`0` KothaKey logcat errors) PASS | **DONE** |

---

## 4. Mandatory Verification Checklist (`v0.5.0-rc.2`, `versionCode = 10`)
- [x] `.\gradlew.bat testDebugUnitTest test lint assembleDebug assembleRelease assembleBenchmark bundleRelease --no-daemon` passes (`131/131` tests, `0` lint errors, `0` new warnings)
- [x] Zero `INTERNET` / `RECORD_AUDIO` / `VIBRATE` / `READ_CONTACTS` in Debug & Release merged manifests
- [x] Zero `java.*` / `android.*` imports in `:engine-phonetic` & `:engine-suggestions`
- [x] Zero Jetpack Compose dependencies added to `:core-design` or `:ime-service`
- [x] 16 KB `zipalign -c -P 16 -v 4` PASS on Debug, Release-unsigned & Benchmark APKs
- [x] `aapt2` R8 Release resolved IME label `0x7f0a0000 → "KothaKey"` in default & `bn` locales + permanent CI guard in `.github/workflows/release-android.yml`
- [x] Single-language audit: zero `/` bilingual headers, zero mixed Latin/Bengali digits, zero hardcoded scroll captions
- [x] Light + Dark + EN + BN + `fontScale = 1.3–1.5` + Portrait + Landscape + `sw600dp` Tablet + Standalone IME visual & `logcat` (`0` errors) verification
- [x] `design_refs/` & `FigmaLinks.txt` remain 100% gitignored (`git ls-files` clean)
