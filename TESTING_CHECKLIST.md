# KothaKey — Testing Checklist

> Note: KothaKey is a native Android IME (with future KMP Desktop targets). Use **JUnit**, **Golden Test Vectors**, **Compose UI Test**, **UI Automator / ADB**, and real Android devices — never browser-only Playwright tests.

## 1. Cross-Platform Shared Core Tests (`commonMain`-clean)
- [x] `:engine-phonetic`: Pure-Kotlin NFC normalization (`য়`/`ড়`/`ঢ়`, `ো`/`ৌ`), `র‍্য` (ZWJ) vs `র্য` (Ref), `ZWNJ`, `ৎ`/`ঃ`/`ঁ`, Golden Test Vectors
- [x] `:engine-phonetic` (Phase 2): 891 cross-platform Golden Phonetic Vectors (`golden_phonetic_vectors.json`: conjuncts, kar-phala, context rules, `র‍্য`/`র্য`, `ৎ`/`ঃ`/`ঁ`/`ং`, digits/punct) + Smart Phonetic Backspace + `BanglaGraphemeSplitter` + `<1ms` benchmark (~0.001ms avg)
- [x] `:engine-suggestions` (Phase 3 & 4): Casual-Roman Skeleton, Ambiguity pairs, Instant Word Toggle, Personal Memory boost, Offline Bigrams, URL/Email/`@mention`/`#hashtag`/IP/`localhost` guard, Inline Calculator (including Bengali digits & `0.1+0.2=0.3`), Offline Date chips (`aj`/`gotokal`/`agamikal`), `KKLX` binary lexicon round-trip & corrupt-byte safety, Bangla suffix expansion (`-গুলো`/`-রা`/`-এর`/`-তে`/`-টা`/`-ই`), and Bilingual Offline Emoji Search + `isGlyphSupported` filter
- [x] `:tools-lexicon-builder` (Phase 4): License gate (allows `CC0`/`MIT`/`Apache-2.0`/`CC-BY`, rejects `GPL`/`MPL`/`CC-BY-SA`), NFC normalization, deduplication, and `KKLX` round-trip

## 2. Android IME & Data Unit Tests (`./gradlew testDebugUnitTest test` — 70/70 Passed)
- [x] `:core-design`: 5 locked presets exist, OLED True Black `#000000`, high-contrast text/key verification
- [x] `:core-data`: `KeyboardConfig` bounds clamping, `DirectBootGuardTest` (locked device guard across all 5 repos), `ClipboardPrivacyGuardTest` (NUL strip, UTF-16 surrogate-pair-safe 8 KB cap, OTP/PIN/Card/JWT skip, `PHONE`/`LINK`/`EMAIL`/`TEXT`, `০–৯↔0–9` toggle), and `KothaKeyDatabaseMigrationTest` (`MIGRATION_1_2`, exported `1.json` + `2.json`, no `fallbackToDestructiveMigration`)
- [x] `:ime-service`: `EditorSecurityGuard`, `ShiftStateMachine`, `KeyboardLayoutEngine`, `SpacebarCursorController`, `UndoStateTracker` (Self-Edit Guard + 9s TTL), `ImePanelStateMachine` (5 panels + Back + sensitive lock), `JuktakkhorCatalog`, and `PendingVoiceCommitStore` (20s TTL + exact match + mismatch paste chip + sensitive block)
- [x] `:app`: Package ID metadata verification

## 3. Automated Quality, Lint, 16 KB AVD E2E & Security Gate
- [x] `./gradlew lint` — 0 errors across all Android modules
- [x] Merged `AndroidManifest.xml` — ZERO `INTERNET` / `ACCESS_NETWORK_STATE` / `RECORD_AUDIO` / `VIBRATE` / `READ_CONTACTS`; `<queries>` present
- [x] 16 KB page-size alignment — `zipalign -c -P 16 -v 4` passes (`Verification successful`)
- [x] 16 KB AVD Live E2E (`KothaKey_Lite_16K`, `PAGESIZE=16384`): Standalone IME Idle/Active PSS profiled, Quick Toolbar, Juktakkhor insertion (`ক্ষ`), Predictive Back (`IME_STILL_SHOWN_AFTER_JUKTAKKHOR_BACK=True`), Emoji + Search, Clipboard, Snippets, `123↔১২৩`, Password Incognito, Landscape, and `0` KothaKey logcat errors
- [x] KMP purity check — zero `java.*` or `android.*` imports in `:engine-phonetic` & `:engine-suggestions`
- [x] Git secret audit — zero `local.properties`, keystores, `.env`, or build artifacts tracked

## 4. Real Android Phone & App Compatibility Matrix
### Phone Test Checklist (Phase 1 Pre-release APK)
- [ ] Enable & select KothaKey from Companion App
- [ ] Live Typing Sandbox: Classic `EditText` typing, backspace, hold-to-repeat backspace, Spacebar swipe cursor
- [ ] Live Typing Sandbox: Compose multiline `OutlinedTextField` typing & rapid backspace (no duplicate/corrupted text)
- [ ] Live Typing Sandbox: Password field activates incognito indicator & forced English ASCII
- [ ] Live Typing Sandbox: Search/Send/Done/Next Enter key icon & action dispatch
- [ ] Multi-touch: Hold Shift + tap letters rapidly; double-tap Shift for Caps Lock
- [ ] Popup preview: Press & release keys quickly without adjacent-key misfires
- [ ] Theme switching (`Light`, `Dark`, `OLED True Black`, `Soft Slate`, `Heritage Minimal`) updates keyboard live
- [ ] Android 16 / Gesture Nav Bar: Bottom row sits cleanly above gesture pill with zero clipping

### Multi-OEM & Third-Party App Matrix (Phase 5)
- [ ] Samsung One UI / Xiaomi HyperOS / Realme ColorOS / Transsion / Stock Pixel
- [ ] WhatsApp, Messenger, Facebook comments, Telegram, Chrome, Firefox, AI Chat apps, Banking/OTP fields
