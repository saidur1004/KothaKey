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

### Phase 2 — Clean-Room Bangla Phonetic Engine (v1.0 Core, TDD-First) *(Built on `dev` → `v0.2.0-alpha.1`, Pending Phone Verification)*
- [x] Versioned clean-room Avro-compatible rule parser (longest-match + prefix/suffix context rules) in KMP-clean `:engine-phonetic`
- [x] Raw Roman buffer, composing region, Smart Phonetic Backspace, `BanglaGraphemeSplitter` & `বাং`↔`EN` instant language toggle
- [x] Optional Bangla phonetic key hints (lowercase + shifted) & Bengali digits (`০–৯`) toggle
- [x] 891 cross-platform Golden Test Vectors (`golden_phonetic_vectors.json`) + `<1ms` per-keystroke benchmark (~0.001ms avg)

### Phase 3 — Offline Suggestions, Ambiguity Ranking & Personal Memory (v1.0 Core)
- [ ] Compact offline Bangla & English binary trie dictionaries (`:engine-suggestions`, KMP-clean)
- [ ] Ambiguous spelling ranking (`ভালো`/`ভাল`, `করি`/`কড়ি`, `তার`/`তাঁর`, `পড়ো`/`পরো`) + Bangladeshi fuzzy aliases (`bh`/`v`, `sh`/`s`, `z`/`j`, `ee`/`i`, `oo`/`u`)
- [ ] Candidate bar UI with **Instant Word Toggle** (`hello` ↔ `হেল্লো`, `ami` ↔ `আমি`)
- [ ] On-device Personal Spelling Memory (strictly disabled in sensitive/incognito fields)

### Phase 4 — Customization, Productivity Tools & Settings Studio (v1.0 Complete)
- [ ] Full Compose Settings UI (Appearance, Layout & Typing, Bangla Phonetic, Sound & Haptic, Privacy Center)
- [ ] Quick Access Toolbar (`১২৩`↔`123` digit toggle, `৳`, `।`, Snippets)
- [ ] Local Clipboard History (Pinned + auto-expire + `EXTRA_IS_SENSITIVE` / OTP guard)
- [ ] Offline Emoji Picker (`androidx.emoji2`)
- [ ] In-app searchable Phonetic Cheat-Sheet + upgraded Live Sandbox

### Phase 5 — Testing, Profiling, Real-Device Dogfooding & Play Store Launch (v1.0 Release)
- [ ] Compose UI tests + UI Automator / ADB IME test scripts + memory/frame profiling
- [ ] Multi-OEM matrix (Samsung One UI, Xiaomi HyperOS, Realme/OPPO ColorOS, Transsion, Pixel) & app matrix (WhatsApp, Messenger, Chrome, Firefox, Compose, banking/password)
- [ ] 2–3 weeks daily-driver dogfooding → GitHub Secrets release signing → Play Store Data Safety & launch

### Phase 6 — Android Polish (v1.5)
- [ ] URL / Email / Code auto-English detection & per-app language mode memory
- [ ] One-handed mode, custom Theme Studio color/background picker, Material You dynamic option
- [ ] Offline local JSON export/import for personal dictionary & snippets (zero cloud)

### Phase 7 — Windows PC IME via KMP + TSF (v2.0)
- [ ] Convert `:engine-phonetic`, `:engine-suggestions`, and shared specs to Kotlin Multiplatform (`jvm`, `mingwX64`)
- [ ] Export lightweight C-ABI DLL (`mingwX64`, zero JVM dependency)
- [ ] Build native C++/COM **Text Services Framework (TSF)** host + Win32/Direct2D caret-near candidate popup + installer

### Phase 8 — macOS IME via KMP + InputMethodKit (v2.5)
- [ ] Add `macosArm64` & `macosX64` KMP targets building an Apple `XCFramework`
- [ ] Build Swift/Obj-C **InputMethodKit (`IMKInputController`)** host + caret-near candidate window
- [ ] Build, code-sign, and notarize on macOS / GitHub Actions `macos-latest` runner
