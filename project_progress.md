# KothaKey — Project Progress & Handoff Log

> Always update this file before pushing to GitHub so any developer or AI agent on another device can resume immediately.

## Snapshot

- **Project:** KothaKey (`io.github.saidur1004.kothakey`)
- **Local Path:** `D:\NativeAppProjects\KothaKey`
- **Remote:** `https://github.com/saidur1004/KothaKey.git` (Public, Proprietary `LICENSE`)
- **Current Version / Milestone Tag:** `0.3.0-alpha01` (`versionCode = 3`) / Pre-release tag `v0.3.0-alpha.1` (on `dev`)
- **Current Phase:** **Phase 3 — Smart Offline Bangla/English Engine & Avro-Superior Features complete on `dev`** → awaiting brief real-phone sanity check & user approval before merging `dev` → `main`
- **Branches:** Strictly 2 branches — `main` (approved Phase 2 + dynamic `SystemBarStyle` fix `15a51fd`) and `dev` (Phase 3 implementation)

## Completed Work

### Step A — Automated Phase 2 16 KB AVD Verification & `dev` → `main` Merge (`15a51fd`)
- Booted lightweight 16 KB page-size AVD (`KothaKey_Lite_16K`, API `37`, `PAGESIZE=16384`, WHPX, `1536 MB` RAM) and verified real touch-typing on `KothaKeyCanvasView`: `আমি ক্ষমা র‍্য `, `সূর্য`, Smart Phonetic Backspace, Spacebar cursor swipe, gesture nav-bar padding, and zero `logcat` crashes/ANRs/BadTokenExceptions.
- Fixed dark-theme status bar icon contrast (`SystemBarStyle.dark`/`light` in `MainActivity.kt`) and added Bangla Auto-Caps guard unit test (`KeyboardLayoutEngineTest`).
- Cleanly shut down emulator, merged `dev` → `main` (`--ff-only`), and pushed both to `origin`.

### Step B — Phase 3: Smart Offline Bangla/English Engine (on `dev` ONLY)
- **KMP `commonMain`-Clean Suggestion Engine (`:engine-suggestions`, zero `java.*`/`android.*` imports):**
  - `OfflineLexiconData.kt`: 100% original clean-room Bangla + English frequency lexicon & Bigram next-word table (`THIRD_PARTY_NOTICES.md`, zero GPL/MPL, `<50 KB` compiled impact).
  - `CasualRomanSkeleton.kt`: Phonetic & consonant skeleton folding (`amra`→`আমরা`, `hothat`→`হঠাৎ`, `chad`→`চাঁদ`, `dukkho`→`দুঃখ`, `brahmonbaria`→`ব্রাহ্মণবাড়িয়া`, `biggan`→`বিজ্ঞান`, `shringkhola`→`শৃঙ্খলা`, `valobashi`→`ভালোবাসি`) + Ambiguity pairs (`ভালো`/`ভাল`, `করি`/`কড়ি`, `তার`/`তাঁর`, `পড়ো`/`পরো`).
  - `SuggestionEngine.kt` (`KothaKeySuggestionEngine`): Zero-Regret Instant Word Toggle (`EN hello`/`office`/`pdf` in Bangla mode & `বাং আমি` in English mode), Offline Bigrams (`আসসালামু`→`আলাইকুম`, `কেমন`→`আছেন`/`আছো`, `ভালো`→`আছি`/`লাগে`, `thank`→`you`), and Personal Spelling Memory ranking.
  - `InlineUtilityEvaluator.kt`: URL/Email/`@mention` Auto-English Guard (`SmartTokenGuard`), Inline Pure-Kotlin Calculator (`=250*4+100` → `১১০০`/`1100`), and Offline Date Chip (`aj`/`today` via Pure-Kotlin `LocalDateSnapshot`).
- **Adaptive Personal Spelling Memory (`:core-data` & `:app`):**
  - `PersonalDictionaryRepository.kt` (Room `user_words`, Direct-Boot gated, `@Volatile` in-memory snapshot, disabled in Password/Incognito fields) + view/delete/clear UI in `:app`.
- **Anti-Jitter Suggestion Bar & Smart Punctuation (`:ime-service`):**
  - Fixed-height Canvas Suggestion Bar inside `KothaKeyCanvasView.kt` (HeliBoard #2965 guard, deterministic text ellipsizing, zero vertical jumping).
  - Double-space → `। ` / `. `, auto-trim pre-punctuation space, and 1-tap transient `↩ Undo` chip.

## Build, Test, Runtime & Security Verification Log (Phase 3 — 2026-12-26)

- **`./gradlew testDebugUnitTest test lint assembleDebug --no-daemon`:** **BUILD SUCCESSFUL (41s)** — **0 lint errors**, 0 compiler warnings.
- **Unit & Golden Tests:** **45 / 45 test methods passed (0 failures, 0 errors)** across 14 suites — including **891 Golden Phonetic Vectors** + 111,000-keystroke benchmark + 8 comprehensive Phase 3 suggestion/casual-Roman/ambiguity/toggle/bigram/URL/calculator/date tests.
- **16 KB AVD Live E2E, Screenshot & Logcat Verification (`KothaKey_Lite_16K`, API 37, `PAGESIZE=16384`):**
  - Classic `EditText`: `amra` → tapped Chip `আমরা` → `assalamu` → tapped Chip `আসসালামু` (verified Bigram `আলাইকুম` + `↩ Undo`) → `hello` → tapped Chip `EN hello` → result **`আমরা আসসালামু hello `**.
  - Compose `OutlinedTextField`: `valo` → tapped Chip `ভালো` → result **`ভালো `** + Bigrams `আছি`/`লাগে` (zero Compose duplication glitches).
  - Screenshots visually audited: crisp aligned chips, zero text clipping, clean gesture nav padding.
  - `dumpsys meminfo`: `98.9 MB` combined PSS (Companion Compose App + IME Service; only `+1.3 MB` over Phase 2).
  - `logcat`: **0 crashes, 0 BadTokenException, 0 WindowLeaked, 0 ANR**.
  - Emulator cleanly terminated after tests (`5.4 GB` RAM free).
- **KMP Purity Audit:** **PASS** — zero `java.*` or `android.*` imports in `:engine-phonetic` and `:engine-suggestions`.
- **Merged Manifest Permission Audit:** **PASS** — ZERO `INTERNET`, ZERO `ACCESS_NETWORK_STATE`, ZERO `READ_CONTACTS`, ZERO `VIBRATE`.
- **Debug APK & 16 KB Alignment:** `app-debug.apk` = **`12.34 MB`** (`+0.04 MB` vs Phase 2's `12.30 MB`); `zipalign -c -P 16 -v 4` → **Verification successful (exit 0)**.

## Known Limitations / Deferred to Phase 4–5

- Visual Juktakkhor Drawer (`ক্ষ`/`জ্ঞ`/`র‍্য`), 1-Tap `১২৩↔123` toolbar button, OTP-safe Clipboard/Snippets Vault, Offline Emoji Picker, and Zero-Internet Voice IME Handoff → **Phase 4**.
- Theme Studio, Material You, Per-App Language Memory, and Local JSON Export/Import → **Phase 5**.
- `dev` has NOT been merged into `main` pending user's quick physical-phone check & approval.

## Next Step

1. User runs a quick 2-minute check of `v0.3.0-alpha.1` on a real phone and approves merging `dev` → `main`.
2. Begin **Phase 4 (Visual Juktakkhor Drawer, 1-Tap `১২৩↔123`, OTP-Safe Clipboard & Snippets, Emoji Picker, Voice Handoff)** on `dev`.
