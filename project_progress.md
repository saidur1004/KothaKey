# KothaKey — Project Progress & Handoff Log

> Always update this file before pushing to GitHub so any developer or AI agent on another device can resume immediately.

## Snapshot

- **Project:** KothaKey (`io.github.saidur1004.kothakey`)
- **Local Path:** `D:\NativeAppProjects\KothaKey`
- **Remote:** `https://github.com/saidur1004/KothaKey.git` (Public, Proprietary `LICENSE`)
- **Current Version / Milestone Tag:** `0.2.0-alpha01` (`versionCode = 2`) / Pre-release tag `v0.2.0-alpha.1` (on `dev`)
- **Current Phase:** **Phase 2 — Clean-Room KMP-Ready Avro-Style Bangla Phonetic Engine complete on `dev`** → awaiting real Android phone testing & user approval before merging `dev` → `main`
- **Branches:** Strictly 2 branches — `main` (approved Phase 1 + Step A hardening `966a2c5`) and `dev` (Phase 2 implementation)

## Completed Work

### Step A — Phase 1 Approval, Hardening & `dev` → `main` Merge (`966a2c5`)
- Verified `ACTION_USER_UNLOCKED` Direct Boot receiver (`RECEIVER_NOT_EXPORTED`, `runCatching` unregister in `onDestroy`, zero pre-unlock CE DataStore/Room access) and backup exclusion rules (`allowBackup="false"`, `dataExtractionRules`, `fullBackupContent="false"`).
- Hardened `KeyPopupPreviewController.show()` against detached/invisible window `BadTokenException` races and added `onWindowHidden()` cleanup in `KothaKeyInputMethodService`.
- Fast-forward merged approved Phase 1 from `dev` → `main` and pushed both branches to `origin`.

### Step B — Phase 2: Clean-Room Bangla Phonetic Engine (on `dev` ONLY)
- **Pure Kotlin (`commonMain`-clean) Engine (`:engine-phonetic`, zero `java.*`/`android.*` imports, zero regex):**
  - `PhoneticRuleSpec.kt` & `KothaKeyPhoneticEngine.kt`: O(1) ASCII first-char bucket dispatch + deterministic longest-match + prefix/suffix context rules (vowel/consonant/digit/boundary/exact), automatic consonant-consonant hasanta joining, inherent `'o'` separation, `rZ` → `র‍্য` (`Ra+ZWJ+্+Ya`) vs `rz`/`ry` → `র্য` (`Ref+Ya`), `য়`/`ড়`/`ঢ়`/`ৎ`/`ঃ`/`ঁ`/`ং`, Bengali digits (`০–৯`), Dari (`।`), Taka (`৳`), and escape sequences (`..`, ``.` ``, ``:` ``, `,,`, `` ` ``).
  - `BanglaUnicodeNormalizer.kt`: Upgraded with malformed combining-order folding (`(য|ড|ঢ)+্+় → (য়|ড়|ঢ়)+্`) and split vowel sign canonicalization (`ে+া` / `া+ে → ো`, `ে+ৗ` / `ৗ+ে → ৌ`) while strictly preserving `ZWJ`/`ZWNJ`.
  - `BanglaGraphemeSplitter.kt`: Safe committed-text backspace unit calculator (surrogate pairs, `র‍্য` ZWJ tail, `্+ZWNJ` — never strands orphan joiners).
  - `PhoneticSession.kt`: Production `AvroPhoneticSession` retaining raw Roman buffer + live Bangla output for Smart Phonetic Backspace and exposing `WordTogglePair` for Phase 3 Instant Word Toggle.
- **Cross-Platform Golden Test Suite & Benchmark:**
  - `engine-phonetic/src/test/resources/golden_phonetic_vectors.json`: **891** curated Bangla words, complex conjuncts, districts, daily phrases, digits & punctuation vectors (including all 40 showcase words: `ক্ষমা`, `ব্রাহ্মণবাড়িয়া`, `স্বাধীনতা`, `র‍্যাম`, `র‍্যাংক`, `সূর্য`, `কার্য`, `জ্ঞান`, `বিজ্ঞান`, `উদ্দেশ্য`, `প্রত্যেক`, `বৈজ্ঞানিক`, `সৌন্দর্য`, `দুঃখ`, `চাঁদ`, `হঠাৎ`, `প্রশ্ন`, `শৃঙ্খলা`, `অঞ্জলি`, `কৃষ্ণ`, `তত্ত্ব`, `ইংরেজি`, etc.).
  - `PhoneticPerformanceTest.kt`: Verified **111,000 incremental keystrokes in ~73–115 ms** (**~0.0007–0.0010 ms/keystroke**, ~1,000× faster than `<1ms` target).
- **IME & Companion App Integration (`:ime-service` & `:app`):**
  - Activated `বাং` ↔ `EN` language switch; Spacebar shows `বাংলা • ফোনেটিক` vs `English`.
  - Top strip shows live Bangla composing preview on the left + raw Roman buffer on the right.
  - Safe `setComposingText` / `finishComposingText` on Space/Enter/punctuation/cursor jump/window hide, Smart Phonetic Backspace while composing, `BanglaGraphemeSplitter` backspace on committed text, and strict English-only + no-compose + no-learning lock on Password/OTP/Email/URI/Incognito fields.
  - Added optional Bangla Phonetic Key Hints (lowercase & shifted `T/D/N/S/R/O/I/U/Z/Y` hints) + Bengali Digits (`০–৯`) toggle + **Bangla Phonetic Test Prompts** card in `:app` Sandbox.

## Build, Test & Security Verification Log (Phase 2 — 2026-12-26)

- **`./gradlew testDebugUnitTest test lint assembleDebug --no-daemon`:** **BUILD SUCCESSFUL (1m 7s)** — **0 lint errors**, 0 compiler warnings.
- **Unit Tests:** **36 / 36 test methods passed (0 failures, 0 errors)** across 13 test suites — validating **891 / 891 Golden Phonetic Vectors** + 111,000-keystroke benchmark (`avg ~0.0010 ms/keystroke`).
- **KMP Purity Audit:** **PASS** — zero `java.*` or `android.*` imports in `:engine-phonetic` and `:engine-suggestions`.
- **Merged Manifest Permission Audit:** **PASS** — ZERO `INTERNET`, ZERO `ACCESS_NETWORK_STATE`, ZERO `READ_CONTACTS`, ZERO `VIBRATE`.
- **Debug APK & 16 KB Alignment:** `app-debug.apk` = `12.30 MB`; `zipalign -c -P 16 -v 4` → **Verification successful (exit 0)**.

## Known Limitations (By Design for Phase 2)

- Offline Bangla/English dictionary suggestions, ambiguous spelling ranking (`ভালো`/`ভাল`, `করি`/`কড়ি`), Bangladeshi fuzzy alias ranking (`bh`/`v`, `sh`/`s`), Instant Word Toggle chip (`hello`↔`হেল্লো`), and Personal Spelling Memory arrive in **Phase 3**.
- In strict rule-based mode (before Phase 3 dictionary ranking), adjacent consonants automatically join unless separated by `'o'` or `` ` `` (e.g., `amora` → `আমরা`, `brahmoNobaRiya` → `ব্রাহ্মণবাড়িয়া`).
- `dev` has NOT been merged into `main` pending physical Android phone testing and explicit user approval.

## Next Step

1. User tests `v0.2.0-alpha.1` APK on a physical Android phone using the Bangla Phonetic Test Prompts.
2. Fix any reported UX/rule/IME quirks on `dev`, then merge Phase 2 into `main` upon user approval.
3. Begin **Phase 3 — Offline Suggestions, Ambiguity Ranking, Instant Word Toggle & Personal Memory** on `dev`.
