# KothaKey — Project Roadmap

## Locked Product Decisions

| Decision | Locked Value |
| :--- | :--- |
| App / Project Name | `KothaKey` (Play Store target: `KothaKey: Bangla Phonetic`) |
| Package ID | `io.github.saidur1004.kothakey` |
| GitHub Remote | `https://github.com/saidur1004/KothaKey.git` (public) |
| v1.0 Layout Scope | Clean-room Avro-style Phonetic Bangla + English QWERTY + Number/Symbol + Quick Toolbar |
| Privacy & Monetization | Zero-Internet, ad-free, Password/OTP/`EXTRA_IS_SENSITIVE` auto-incognito |
| Rendering | Custom Android `View`/`Canvas` in IME + Jetpack Compose + Material 3 in Settings app |
| Theme Presets | Light, Dark, OLED True Black, Soft Slate, Heritage Minimal |
| SDK Baseline | `minSdk = 26` (Android 8.0), `compileSdk = 36`, `targetSdk = 36` (Android 16), 16 KB page-size safe |
| Branching Model | Strictly `main` (approved milestones) and `dev` (all active work) |

## Milestones & Phases

### Phase 0 — Bootstrap & Architecture Skeleton *(Current)*
- [x] Verify PC environment (RAM/CPU/Disk/JDK/SDK/Gradle/Git) & remote repo
- [x] Research AGP 9.1.x, API 36, 16 KB page size & Android IME pitfalls
- [x] Scaffold 6-module Gradle project + 5 locked theme presets + Direct Boot & Edge-to-Edge skeletons
- [x] Write all 8 mandatory root documentation files
- [x] Pass unit tests, lint, `assembleDebug`, and zero-permission security audit
- [ ] Push `main` and `dev` after user approval

### Phase 1 — Vertical Slice Custom Canvas IME (`dev`)
- [ ] Pre-computed key grid geometry + hardware-accelerated `Canvas` renderer
- [ ] Multi-touch `pointerId` press/move/release tracking + repeat Backspace
- [ ] English QWERTY + Number/Symbol layout + Shift state machine
- [ ] Key popup preview + haptic feedback + sound toggle
- [ ] Spacebar swipe cursor control + quick language switch key

### Phase 2 — Clean-Room Bangla Phonetic Engine (TDD-first)
- [ ] Pure Kotlin rule parser implementing Avro-style phonetic grammar (zero copied GPL/MPL code)
- [ ] Raw Roman buffer + composing region + instant phonetic backspace (undo last Roman char & re-transliterate)
- [ ] Unicode NFC normalization + `য়`/`ড়`/`ঢ়` + `র‍্য` (ZWJ) vs `র্য` (Ref) + `ৎ`/`ঃ`/`ঁ`
- [ ] 500+ automated unit tests covering conjuncts, kar-phala, and edge cases

### Phase 3 — Offline Suggestions & Personal Memory
- [ ] Compact offline Bangla & English binary trie dictionaries
- [ ] Candidate bar UI with Bangla ↔ English instant word toggle chip
- [ ] Local spelling preference boost (disabled automatically in sensitive/incognito fields)

### Phase 4 — Customization, Tools & Companion Settings App
- [ ] Full Compose Settings UI (Appearance, Layout & Typing, Bangla Phonetic, Sound & Haptic, Privacy Center)
- [ ] Optional Number Row, Bangla key hints, key shape style (`Rounded`, `Pill`, `Classic`, `Borderless`), height slider
- [ ] Quick Access Toolbar (`১২৩`↔`123` digit toggle, `৳`, `।`, Snippets)
- [ ] Local Clipboard History (OTP-safe + `EXTRA_IS_SENSITIVE` guard + Pinned vs auto-expire)
- [ ] Offline Emoji Picker (`androidx.emoji2`)
- [ ] In-app Phonetic Cheat-Sheet + Live Typing Sandbox

### Phase 5 — Testing, Profiling & Multi-Device Dogfooding
- [ ] Compose UI tests + UI Automator / ADB IME test scripts
- [ ] Memory & frame latency profiling (targets: `<16ms` key response, `~25–45MB` idle RAM)
- [ ] Real-device compatibility matrix (Samsung One UI, Xiaomi HyperOS, Realme/OPPO ColorOS, Transsion, Pixel)
- [ ] App matrix (WhatsApp, Messenger, Chrome, Firefox, Compose TextFields, banking/password inputs)
- [ ] 2–3 weeks personal daily-driver dogfooding

### Phase 6 — Play Store Release Readiness
- [ ] Verify latest Google Play Target API & Data Safety requirements
- [ ] Release signing setup (keystore stored strictly outside Git!)
- [ ] APK/AAB Analyzer audit (zero `INTERNET`, 16 KB alignment check, R8 verification)
- [ ] App icon, branding assets, Play Store screenshots & privacy policy hosting
- [ ] Merge approved milestone `dev` → `main` & publish
