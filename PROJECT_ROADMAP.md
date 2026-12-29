# KothaKey — Project Roadmap (Android → Windows → macOS)

## Locked Product & Architecture Decisions

| Decision | Locked Value |
| :--- | :--- |
| App / Project Name | `KothaKey` (Play Store target: `KothaKey: Bangla Phonetic`) |
| Package ID | `io.github.saidur1004.kothakey` |
| GitHub Remote | `https://github.com/saidur1004/KothaKey.git` (Public, Proprietary License) |
| Platform Sequence | **1. Android** → **2. Windows PC (TSF)** → **3. macOS (InputMethodKit)** via KMP shared core |
| Privacy & Monetization | Zero-Internet (no `INTERNET` permission), ad-free, Password/OTP/`EXTRA_IS_SENSITIVE` auto-incognito |
| Android Rendering | Custom Android `View`/`Canvas` in IME + Jetpack Compose + Material 3 in Settings app |
| Theme Presets | Light, Dark, OLED True Black, Soft Slate, Heritage Minimal |
| Android SDK Baseline | `minSdk = 26` (Android 8.0), `compileSdk = 36`, `targetSdk = 36` (Android 16), 16 KB page-size verified |
| Git Branching | Strictly `main` (approved milestones) & `dev` (active work). No feature branches. |
| CI/CD Policy | On-demand APK builds via `v*` tags / `workflow_dispatch` only; lightweight PR guard on `main` PRs |

---

## Avro-Superior Bangla Phonetic & Productivity Blueprint

KothaKey preserves Bangladeshi Avro Phonetic muscle memory via a **100% clean-room Kotlin parser** (zero GPL/MPL copied code) while improving upon traditional phonetic keyboards:
1. **Strict Pure-Kotlin NFC & Joiner Engine:** Canonical `য়`/`ড়`/`ঢ়`/`ৎ`/`ঃ`/`ঁ`, two-part vowel folding (`ো`/`ৌ`), and explicit `র‍্য` (ZWJ) vs `র্য` (Ref) distinction across every OS.
2. **Context-Aware Bangla Dictionary & Ambiguity Ranking:** Smart ranking for commonly confused pairs (`ভালো`/`ভাল`, `করি`/`কড়ি`, `তার`/`তাঁর`, `পড়ো`/`পরো`).
3. **Bangladeshi Habit Fuzzy/Alias Suggestions:** Tolerant suggestions for `bh`/`v`, `sh`/`s`/`S`, `z`/`j`, `ee`/`i`, `oo`/`u`.
4. **Instant Word Toggle:** Flip a mistyped word between Bangla and raw English (`hello` ↔ `হেল্লো`, `ami` ↔ `আমি`) in one tap without deleting.
5. **Smart Phonetic Backspace:** Unwinds the last Roman character and re-transliterates while composing; deletes safely by grapheme/conjunct on committed text.
6. **Personal Spelling Memory:** 100% on-device frequency boost (automatically disabled in password/incognito fields).
7. **Bangladeshi Daily Productivity:** One-tap `১২৩` ↔ `123` digit toggle, quick `৳` & `।`, pinned + auto-expire OTP-safe clipboard, Quick Snippets, and in-app Phonetic Cheat-Sheet + Live Sandbox.
8. **Cross-Platform Offline Sync (Future):** Local JSON export/import of personal dictionary & snippets between Android, Windows, and macOS with zero cloud servers.

---

## Phased Milestones

### Phase 0 — Foundation, KMP Purity & On-Demand CI/CD *(Complete)*
- [x] Verify PC environment (RAM/CPU/Disk/JDK/SDK/Gradle/Git) & remote repo
- [x] Research AGP 9.1.1, Kotlin 2.3.10 + KSP 2.3.6, API 36 Edge-to-Edge, 16 KB alignment & IME pitfalls
- [x] Scaffold 6-module Gradle project with 5 locked themes, Direct Boot guards & pure-Kotlin `BanglaUnicodeNormalizer`
- [x] Add `LICENSE`, on-demand `.github/workflows/release-android.yml` & lightweight `pr-check.yml`, plus all 8 mandatory docs
- [x] Pass unit tests, lint, `assembleDebug`, Zero-Internet manifest audit & 16 KB `zipalign` verification

### Phase 1 — Vertical Slice Custom Canvas IME (`v0.1.0-alpha.1`) *(Approved & Merged to `main`)*
- [x] Full English QWERTY, Shift (single-tap + double-tap Caps Lock + hold-shift multi-touch), `?123` & `=\<` symbol layouts
- [x] Dynamic `imeOptions` Enter key (`Search`, `Send`, `Done`, `Next`, `Go`, `Prev`, `IME_FLAG_NO_ENTER_ACTION`)
- [x] Multi-touch `pointerId` tracking + Key Popup Preview with FlorisBoard #3361 release lock
- [x] Backspace hold-to-repeat with safe timer cleanup + Spacebar horizontal swipe cursor control
- [x] Haptic feedback & sound hook wired to `@Volatile` config snapshot + instant 5-theme switching
- [x] Android 16 Edge-to-Edge `WindowInsetsCompat` bottom padding & dynamic density/height layout
- [x] Companion App **Live Typing Sandbox** (classic `EditText`, Compose multiline `OutlinedTextField`, Password field, IME action test field)
- [x] Automated unit tests (27/27) + pre-release APK published via `v0.1.0-alpha.1` for real-phone testing

### Phase 2 — Clean-Room Bangla Phonetic Engine (v1.0 Core, TDD-First) *(Approved, Verified on 16KB AVD & Merged to `main`)*
- [x] Versioned clean-room Avro-compatible rule parser (longest-match + prefix/suffix context rules) in KMP-clean `:engine-phonetic`
- [x] Raw Roman buffer, composing region, Smart Phonetic Backspace, `BanglaGraphemeSplitter` & `বাং`↔`EN` instant language toggle
- [x] Optional Bangla phonetic key hints (lowercase + shifted) & Bengali digits (`০–৯`) toggle
- [x] 891 cross-platform Golden Test Vectors (`golden_phonetic_vectors.json`) + `<1ms` per-keystroke benchmark (~0.001ms avg)

### Phase 3 — Smart Offline Bangla/English Engine & Avro-Superior Features *(Approved, Hardened & Merged to `main` — `v0.3.0-alpha.1`)*
- [x] License-verified clean-room compact offline Bangla & English lexicon (`THIRD_PARTY_NOTICES.md`, zero GPL/MPL, `<50 KB` footprint)
- [x] **Casual-Roman Skeleton Index** (`amra`→`আমরা`, `hothat`→`হঠাৎ`, `chad`→`চাঁদ`, `dukkho`→`দুঃখ`, `brahmonbaria`→`ব্রাহ্মণবাড়িয়া`, `biggan`→`বিজ্ঞান`, `shringkhola`→`শৃঙ্খলা`, `valobashi`→`ভালোবাসি`) + Ambiguity pairs (`ভালো`/`ভাল`, `করি`/`কড়ি`, `তার`/`তাঁর`, `পড়ো`/`পরো`)
- [x] **Zero-Regret Instant Word Toggle** (1-tap `EN` chip in Bangla mode for `hello`/`office`/`pdf` + optional `বাং` chip in English mode)
- [x] **Adaptive Personal Spelling Memory** (Room `user_words` with `@Volatile` snapshot, strictly disabled in Password/Incognito & Direct Boot pre-unlock, view/delete UI in `:app`)
- [x] **Lightweight Offline Bigram Next-Word Prediction** (`আসসালামু`→`আলাইকুম`, `কেমন`→`আছেন`/`আছো`, `ভালো`→`আছি`/`লাগে`, `thank`→`you`)
- [x] **URL / Email / `@mention` / `#hashtag` / IP / `localhost` Auto-English Guard** + configurable Double-Space toggle
- [x] **Smart Punctuation & Self-Edit-Guarded Undo Chip** (double-space → `। ` / `. `, pre-punctuation space auto-trim, 1-tap `↩ Undo` chip with 9s TTL)
- [x] **Inline Pure-Kotlin Offline Calculator (`=২৫০*৪+১০০` / `=0.1+0.2` → `0.3`) & Offline Date Chips (`aj`/`gotokal`/`agamikal`)**
- [x] Fixed-height anti-jitter Canvas Suggestion Bar with deterministic width ellipsizing (HeliBoard #2965 guard)

### Phase 4 — Rich Utility Panels, Voice Bridge & Lexicon Scaling *(Approved, 7-Risk Hardened & Merged to `main` — `897f9e9`)*
- [x] Fixed-Height IME Panel State Machine (`KEYBOARD | JUKTAKKHOR | EMOJI | CLIPBOARD | SNIPPETS`) with lazy panel inflation, `onTrimMemory()` release, and Android 8–16 Predictive Back handling
- [x] Visual Juktakkhor & Kar-Fola Quick Drawer (57 tiles across 4 categories with phonetic hints `kSh`, `jNG`, `rZ`...)
- [x] 1-Tap `১২৩ ↔ 123` digit toggle right in the Quick Access Toolbar + clamped `fontScale` (`0.85–1.5`) & landscape height cap
- [x] OTP-Safe Ephemeral & Pinned Local Clipboard Manager (`EXTRA_IS_SENSITIVE` + OTP/PIN/Card/JWT heuristic, UTF-16 surrogate-pair-safe 8 KB cap, 60-item cap, auto-expire, 1-tap `০–৯↔0–9` converter) + real Native SQLite verified Room `v1→v2` Migration
- [x] Personal Quick Snippets Vault (`:app` Manager + IME `⚡` panel, hidden in Password/Incognito)
- [x] Expanded Offline Emoji Picker (560+ emojis, bilingual Bangla/English in-panel search, `Paint.hasGlyph()` anti-tofu filter, Recent Emojis)
- [x] Dual-Mode Zero-Permission Bangla-English Voice Typing Bridge (`VoiceBridgeActivity` task-isolated & rotation-hardened + `PendingVoiceCommitStore` + Robolectric verified)
- [x] Compiled Clean-Room `KKLX` Binary Lexicon (`3,022` entries in `53.5 KB` async loaded + Bangla Suffix Support + `:tools-lexicon-builder`)

### Phase 5 — Full Redesign, Vector IME, Voice Hardening & Play Store RC (`v0.5.0-rc.2`, Pending Phone Verification)
- [x] Full Flat Tonal Companion App Redesign (`Try`, `Themes`, `Typing`, `Saved`) + Unified Dialogs (`KothaKeyConfirmDialog`, `KothaKeyQuickSnippetDialog`, `KothaKeyVoicePackHelpDialog`, `KothaKeyAboutPrivacyDialog`) + Decoupled App Appearance (`System / Light / Dark`) + WCAG AA contrast & locale-aware digits
- [x] Custom Canvas Vector IME Redesign (27 zero-allocation `Path` vector icons, harmonized 6 presets + Material You, `>= 5.0:1` `বাং করি`/`EN` chip contrast, Android 16 Edge-to-Edge Portrait/Landscape insets fix, polished 6 sub-panels & 15-tile `>` Tools)
- [x] Deep Bangla-English Voice Hardening (`VoiceBridgeActivity` timeout & speech error/empty/cancel status, `VoiceInputHelper` API 26–27 null-token & subtype fix, `PendingVoiceCommitStore` 20s TTL paste-chip & Password block)
- [x] Non-debuggable R8 Release APK (`1.96 MB`), Installable R8 Benchmark APK (`1.97 MB`), Debug APK (`12.95 MB`), Play Store AAB (`4.45 MB`), R8 Standalone IME PSS (`29.15 MB` Idle / `29.70 MB` Active), permanent CI `aapt2` resolved-label guard (`0x7f0a0000 → "KothaKey"`), and `131/131` passing tests
- [x] Play Store & Privacy Package (`docs/privacy-policy.html`, `PRIVACY_POLICY.md`, `PLAY_STORE_LISTING.md`, `PLAY_STORE_RELEASE_GUIDE.md`, `KMP_NEXT_STAGE.md`)
- [ ] User physical-phone verification → `dev` → `main` merge → Signed Play Console Closed Testing (12+ testers, 14 days) → v1.0 Production Launch

### Phase 6 — Android Polish & Optional Zero-Internet-Safe AI Add-on (v1.5–v1.8)
> Full ADR, `AiSafetyPolicy`, fixed-height `AI_ASSISTANT` UI spec, KMP contract & risk register: see `AI_ROADMAP.md`. **Core KothaKey APK remains strictly Zero-`INTERNET` & Zero-`RECORD_AUDIO` forever.**
- [ ] **v1.5 Android Polish:** One-handed mode, Tablet/Foldable split layout tuning, optional secondary Bangla layouts (Probhat / National)
- [ ] **Phase 6A (v1.6 — AI Add-on MVP):** Separate signature-verified optional AI Add-on APK (Local-first AICore/quantized + optional BYO key inside Add-on only), fixed-height `AI_ASSISTANT` Preview-Diff + Undo panel, **Smart Grammar & Spell Fix (BN/EN)**, and **Context-Aware Banglish → শুদ্ধ বাংলা**
- [ ] **Phase 6B (v1.7 — Rewrite & Translation):** **Tone Changer** (`Professional`, `Polite`, `Casual`, `Short Summary`) and **Instant Bangla ↔ English Translation**
- [ ] **Phase 6C (v1.8 — Smart Reply & Voice Cleanup):** Explicit-tap **Smart Reply Suggestions** (copied/selected text only) and **Voice-to-Clean-Text** formatting after `VoiceBridgeActivity`

### Phase 7 — Windows PC IME via KMP + TSF (v2.0)
- [ ] Convert `:engine-phonetic`, `:engine-suggestions` (including `AiAssistantContract` & `AiSafetyPolicy`), and shared specs to Kotlin Multiplatform (`jvm`, `mingwX64`)
- [ ] Export lightweight C-ABI DLL (`mingwX64`, zero JVM dependency)
- [ ] Build native C++/COM **Text Services Framework (TSF)** host + Win32/Direct2D caret-near candidate popup + installer

### Phase 8 — macOS IME via KMP + InputMethodKit (v2.5)
- [ ] Add `macosArm64` & `macosX64` KMP targets building an Apple `XCFramework`
- [ ] Build Swift/Obj-C **InputMethodKit (`IMKInputController`)** host + caret-near candidate window
- [ ] Build, code-sign, and notarize on macOS / GitHub Actions `macos-latest` runner
