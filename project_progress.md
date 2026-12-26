# KothaKey — Project Progress & Handoff Log

> Always update this file before pushing to GitHub so any developer or AI agent on another device can resume immediately.

## Snapshot

- **Project:** KothaKey (`io.github.saidur1004.kothakey`)
- **Local Path:** `D:\NativeAppProjects\KothaKey`
- **Remote:** `https://github.com/saidur1004/KothaKey.git` (Public, Proprietary `LICENSE`)
- **Current Version / Milestone Tag:** `0.4.0-alpha01` (`versionCode = 4`) / Pre-release tag `v0.4.0-alpha.1` (on `dev`)
- **Current Phase:** **Phase 4 — Rich Utility Panels, OTP-Safe Clipboard, Snippets, Offline Emoji, Dual-Mode Zero-Permission Voice Bridge & KMP Binary Lexicon Prep complete on `dev`** → awaiting brief real-phone sanity check & user approval before merging `dev` → `main`
- **Branches:** Strictly 2 branches — `main` (approved Phase 3 + Step A Hardening `181bb5a`, CI Run `#51960285591`) and `dev` (Phase 4 implementation)

## Completed Work

### Step A — Phase 3 Hardening Audit & `dev` → `main` Merge (`181bb5a`)
- Verified `v0.3.0-alpha.1` CI workflow (`https://github.com/saidur1004/KothaKey/actions/runs/51960285591`) and live `.apk` + `.sha256` release assets.
- Hardened `InlineCalculator` (Bengali digits `=২৫০*৪+১০০`, `=0.1+0.2`→`0.3` precision, `=5/0`/`NaN`/overflow/incomplete expression guards, length cap), `LocalDateSnapshot` (`aj`/`gotokal`/`agamikal`, KMP-clean injected date/offset), `SmartTokenGuard` (`localhost:8080`, IPv4, `#hashtag`, `file.pdf`, `10:30`, `https://kothakey.io।`, configurable Double-Space toggle), and `UndoStateTracker` (Self-Edit Guard + 9s TTL).
- Added `DirectBootGuardTest` proving locked device (`isUserUnlocked == false`) never touches CE Room/DataStore.
- Merged `dev` → `main` cleanly (`181bb5a`) and pushed to `origin`.

### Step B — Phase 4: Rich Utility Panels, Voice Bridge & Lexicon Scaling (on `dev` ONLY)
- **Fixed-Height IME Panel State Machine & Lazy Views (`:ime-service`, zero Compose):**
  - `KothaKeyImeHostView.kt` strictly locks host and all sub-panels (including Emoji Search) to `canvasView`'s exact `onMeasure` height (`MeasureSpec.EXACTLY`), eliminating host layout jump.
  - Lazy instantiation of `JuktakkhorPanelView`, `EmojiPanelView`, `ClipboardPanelView`, and `SnippetsPanelView`, releasing unused panels/caches on `onTrimMemory()`.
  - Full Android 8–16 Back handling: `onKeyDown`/`onKeyUp` (`KEYCODE_BACK`) + Android 13–16 `OnBackInvokedDispatcher` callback so Back closes open sub-panels back to `KEYBOARD` before ever dismissing the IME.
  - Upgraded **Quick Access Toolbar** (`যুক্ত`, `😊`, `📋`, `⚡`, `১২৩`/`123`, `🎤`, `⚙`), clamped `fontScale` (`0.85f–1.5f`), landscape height cap (`<=220dp`), and Portrait↔Landscape composing word preservation.
- **Visual Juktakkhor & Kar-Fola Quick Drawer:** 57 Bangla conjuncts, phola, ref, and marks across 4 categories (`জনপ্রিয়`, `ক্ষ/জ্ঞ/র‍্য`, `ফলা ও রেফ`, `চিহ্ন`) with phonetic hints (`kSh`, `jNG`, `rZ`...).
- **OTP-Safe Ephemeral & Pinned Clipboard Manager (`:core-data` + `:ime-service`):**
  - Explicit non-destructive Room **v1 → v2 Migration (`MIGRATION_1_2`)** with exported `1.json` & `2.json` schemas (`fallbackToDestructiveMigration()` strictly prohibited and verified by unit test).
  - Android 13+ `ClipDescription.EXTRA_IS_SENSITIVE` check + Android 8–12 OTP/PIN/Card/JWT heuristic skip, `\u0000` null strip, UTF-16 surrogate-pair-safe 8 KB truncation, 60-item cap, configurable auto-expire (`1h`/`24h`/`72h`), Pin/Unpin, `PHONE`/`LINK`/`EMAIL`/`TEXT` badges, and **1-Tap `০–৯ ↔ 0–9` digit converter**.
- **Personal Quick Snippets Vault:** Offline Room storage, pinned ordering, 1-tap insertion from IME `⚡` panel, full add/pin/delete management in `:app`, strictly hidden in Password/Incognito fields.
- **Lightweight Offline Emoji Picker + Bilingual Search:** 103 curated emojis with offline Bangla/English keyword search (`হাসি`/`hashi`/`smile`, `ভালোবাসা`/`love`, `দেশ`/`bangladesh`...) via built-in in-panel search strip (never steals host focus!), `Paint.hasGlyph()` anti-tofu filter, and Recent Emojis tab (disabled in Password/Incognito).
- **Dual-Mode Zero-Permission Bangla-English Voice Typing Bridge:**
  - Zero `INTERNET`, zero `RECORD_AUDIO` permissions; `<queries>` for `RecognitionService`/`RECOGNIZE_SPEECH`.
  - Transparent `VoiceBridgeActivity` (`bn-BD` / `bn-IN` / `en-US`, long-press `🎤` for inline locale strip) + `PendingVoiceCommitStore` (20s TTL, exact package/field auto-insert vs mismatch 1-tap paste chip, Password/Sensitive strictly blocked) + fallback to system Voice IME (`switchInputMethod`) + graceful inline guidance.
- **KMP-Clean Lexicon Scaling (`:engine-suggestions` + dev-only `:tools-lexicon-builder`):**
  - `KothaKeyBinaryLexicon` (`KKLX` v1 pure-Kotlin `ByteArray` encoder/decoder) + `BanglaSuffixSupport` (`-গুলো`, `-রা`, `-এর`, `-তে`, `-কে`, `-এ`, `-টা`, `-টি`, `-ও`, `-ই`) + dev-only license-enforcing `:tools-lexicon-builder` CLI (`<= 2.5 MB` budget, permissive licenses only, rejects GPL/LGPL/MPL/CC-BY-SA).
- **Companion App (`:app`):** 3-tab UI (`Sandbox`, `Controls`, `Vault & Privacy`) with Quick Snippets Manager, Voice & Offline Pack Settings shortcut, and Panic Clear with confirmation dialog (`Clipboard`, `Personal Memory`, `Recent Emojis`, `All Local Data`).

## Build, Test, Runtime & Security Verification Log (Phase 4 — 2026-12-26)

- **`./gradlew testDebugUnitTest test lint assembleDebug --no-daemon`:** **BUILD SUCCESSFUL** — **0 lint errors**, **70 / 70 unit tests passed (0 failures)** across all 7 modules (including 891 Golden Phonetic Vectors, Room `MIGRATION_1_2` & schema export verification, Direct Boot locked guard across all 5 repos, OTP/surrogate-pair Clipboard guard, `KKLX` binary round-trip + `:tools-lexicon-builder` license gate, Bangla suffixes, Emoji search, Panel state machine, and `PendingVoiceCommitStore`).
- **16 KB AVD Live E2E, Standalone RAM & Screenshot Audit (`KothaKey_Lite_16K`, API 37, `PAGESIZE=16384`):**
  - **Standalone IME PSS RAM** (Companion App force-stopped BEFORE enabling IME, running inside Android System Settings Search):
    - Idle PSS (debug build): `~65.7–76.2 MB` (Java Heap `11.2 MB`)
    - Active PSS after opening ALL 4 lazy panels + Emoji Search + Voice (debug build): **`83.4 MB`** (`85,357 KB`; Java Heap `12.0 MB`, only `+0.8 MB` delta across all 4 panels!)
    - Architecture decision: **Single-process retained** (avoids Room/DataStore multi-process corruption; stays within active budget with lazy panels + `onTrimMemory()`).
  - Visually verified screenshots: Quick Access Toolbar, Juktakkhor (`ক্ষ` inserted into Settings Search), Predictive Back (`IME_STILL_SHOWN_AFTER_JUKTAKKHOR_BACK=True`), Emoji + Bilingual Search, Clipboard, Snippets, `123 ↔ ১২৩` (`১–০` row live switch), Companion App `Sandbox` & `Vault & Privacy`, Password `Auto-Incognito`, and Landscape rotation.
  - `logcat`: **0 KothaKey crashes, 0 BadTokenException, 0 WindowLeaked, 0 ANR**.
  - Emulator cleanly shut down after test (`6.02 GB` RAM free).
- **KMP Purity Audit:** **PASS** — `0` `java.*`/`android.*` imports in `:engine-phonetic` and `:engine-suggestions`.
- **Merged Manifest Audit:** **PASS** — ZERO `INTERNET`, ZERO `RECORD_AUDIO`, ZERO `VIBRATE`, ZERO `READ_CONTACTS`; `<queries>` present; `android:allowBackup="false"`.
- **Debug APK & 16 KB Alignment:** `app-debug.apk` = **`12.47 MB`** (`+0.13 MB` vs Phase 3); `zipalign -c -P 16 -v 4` → **Verification successful (exit 0)**.

## Known Limitations / Next Phase (Phase 5)

- Current bundled clean-room seed lexicon holds **~256 Bangla roots (~2,500+ inflected forms via suffix expansion) + ~165 Casual-Roman aliases + ~124 English words**. Dropping a verified permissive-licensed 15k–50k corpus into `:tools-lexicon-builder` produces `assets/kothakey_lexicon.kklx` which loads automatically at runtime.
- Theme Studio, Material You, Per-App Language Memory, Local JSON Export/Import, and Play Store release signing → **Phase 5**.
- `dev` has NOT been merged into `main` pending user's physical-phone check & approval of `v0.4.0-alpha.1`.

## Next Step

1. User runs a 2-minute physical-phone check of `v0.4.0-alpha.1` and approves merging `dev` → `main`.
2. Begin **Phase 5 (Theme Studio, Material You, Per-App Language Memory, Local JSON Export/Import & Release Hardening)** on `dev`.
