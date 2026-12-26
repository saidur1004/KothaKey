# KothaKey — Testing Checklist

> Note: KothaKey is a native Android IME (with future KMP Desktop targets). Use **JUnit**, **Golden Test Vectors**, **Compose UI Test**, **UI Automator / ADB**, and real Android devices — never browser-only Playwright tests.

## 1. Cross-Platform Shared Core Tests (`commonMain`-clean)
- [x] `:engine-phonetic`: Pure-Kotlin NFC normalization (`য়`/`ড়`/`ঢ়`, `ো`/`ৌ`), `র‍্য` (ZWJ) vs `র্য` (Ref), `ZWNJ`, `ৎ`/`ঃ`/`ঁ`, Golden Test Vectors
- [x] `:engine-phonetic` (Phase 2): 891 cross-platform Golden Phonetic Vectors (`golden_phonetic_vectors.json`: conjuncts, kar-phala, context rules, `র‍্য`/`র্য`, `ৎ`/`ঃ`/`ঁ`/`ং`, digits/punct) + Smart Phonetic Backspace + `BanglaGraphemeSplitter` + `<1ms` benchmark (~0.001ms avg)
- [x] `:engine-suggestions` (Phase 3 & 4): Casual-Roman Skeleton, Ambiguity pairs, Instant Word Toggle, Personal Memory boost, Offline Bigrams, URL/Email/`@mention`/`#hashtag`/IP/`localhost` guard, Inline Calculator (including Bengali digits & `0.1+0.2=0.3`), Offline Date chips (`aj`/`gotokal`/`agamikal`), `KKLX` binary lexicon round-trip & corrupt-byte safety, Bangla suffix expansion (`-গুলো`/`-রা`/`-এর`/`-তে`/`-টা`/`-ই`), and Bilingual Offline Emoji Search + `isGlyphSupported` filter
- [x] `:tools-lexicon-builder` (Phase 4): License gate (allows `CC0`/`MIT`/`Apache-2.0`/`CC-BY`, rejects `GPL`/`MPL`/`CC-BY-SA`), NFC normalization, deduplication, and `KKLX` round-trip

## 2. Android IME, Robolectric & Real SQLite Unit Tests (`./gradlew testDebugUnitTest test` — 74/74 Passed)
- [x] `:core-design`: 6 presets (5 locked + Material You), OLED True Black `#000000`, high-contrast text/key verification
- [x] `:core-data`: Real Robolectric `ShadowUserManager` `DirectBootGuardTest` (all 5 repos + unlock recovery), real Android Native SQLite `KothaKeyDatabaseMigrationTest` (`v1→v2` data preservation + schema identity validation), `ClipboardPrivacyGuardTest`, and `Phase5FeaturesTest` (Theme Studio bounds/WCAG contrast, Per-App Language Memory + sensitive block, Local JSON Backup round-trip/Clipboard exclusion/malformed & >2 MB guards)
- [x] `:ime-service`: `EditorSecurityGuard`, `ShiftStateMachine`, `KeyboardLayoutEngine`, `SpacebarCursorController`, `UndoStateTracker`, `ImePanelStateMachine`, `JuktakkhorCatalog`, `PendingVoiceCommitStore`, and real Robolectric `VoiceBridgeActivityTest` (rotation guard, locale intent, `RESULT_OK`/`RESULT_CANCELED`)
- [x] `:tools-lexicon-builder`: License gate (`CC0`/`MIT`/`Apache-2.0`/`CC-BY` allowed; `GPL`/`MPL`/`CC-BY-SA` rejected) + `3,022`-entry `KKLX` seed load benchmark (`< 50ms`)
- [x] `:app`: Package ID metadata verification

## 3. Automated Quality, Lint, Multi-Screen 16 KB AVD E2E & Release Gate
- [x] `./gradlew lint` — 0 errors across all Android modules
- [x] Merged `AndroidManifest.xml` (BOTH Debug & Release) — ZERO `INTERNET` / `ACCESS_NETWORK_STATE` / `RECORD_AUDIO` / `VIBRATE` / `READ_CONTACTS`; `<queries>` present; `VoiceBridgeActivity` isolated (`taskAffinity=""`, `excludeFromRecents`, `noHistory`, `standard`)
- [x] 16 KB page-size alignment — `zipalign -c -P 16 -v 4` passes on BOTH Debug (`12.60 MB`) and R8 Release (`1.82 MB`) APKs
- [x] Multi-Screen 16 KB AVD E2E on R8 non-debuggable `app-benchmark.apk` (`PAGESIZE=16384`): Portrait, Landscape, `fontScale=1.4`, Compact `720x1520 @ 320dpi`, Fixed-Height Emoji Search, Predictive Back (`True`), Onboarding, Theme Studio Preview, `বাংলা` UI, Local JSON Backup, Standalone IME PSS (`33.5 MB` Idle / `39.3 MB` Active), and `0` KothaKey logcat errors
- [x] KMP purity check — zero `java.*` or `android.*` imports in `:engine-phonetic` & `:engine-suggestions`
- [x] Git secret & repo cleanliness audit — zero `local.properties`, keystores, `.env`, logs, or screenshots tracked (`scripts/e2e/output/` gitignored)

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
