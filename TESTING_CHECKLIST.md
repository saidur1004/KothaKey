# KothaKey — Testing Checklist

> Note: KothaKey is a native Android IME (with future KMP Desktop targets). Use **JUnit**, **Golden Test Vectors**, **Compose UI Test**, **UI Automator / ADB**, and real Android devices — never browser-only Playwright tests.

## 1. Cross-Platform Shared Core Tests (`commonMain`-clean)
- [x] `:engine-phonetic`: Pure-Kotlin NFC normalization (`য়`/`ড়`/`ঢ়`, `ো`/`ৌ`), `র‍্য` (ZWJ) vs `র্য` (Ref), `ZWNJ`, `ৎ`/`ঃ`/`ঁ`, Golden Test Vectors
- [x] `:engine-phonetic` (Phase 2): 891 cross-platform Golden Phonetic Vectors (`golden_phonetic_vectors.json`: conjuncts, kar-phala, context rules, `র‍্য`/`র্য`, `ৎ`/`ঃ`/`ঁ`/`ং`, digits/punct) + Smart Phonetic Backspace + `BanglaGraphemeSplitter` + `<1ms` benchmark (~0.001ms avg)
- [x] `:engine-suggestions` (Phase 3): Casual-Roman Skeleton (`amra`, `hothat`, `chad`, `dukkho`, `brahmonbaria`, `biggan`, `shringkhola`, `valobashi`), Ambiguity pairs (`ভালো`/`ভাল`, `করি`/`কড়ি`, `তার`/`তাঁর`, `পড়ো`/`পরো`), Instant Word Toggle, Personal Memory boost, Offline Bigrams, URL/Email/`@mention` guard, Inline Calculator (`=250*4+100`), Offline Date chip (`aj`/`today`)

## 2. Android IME & Data Unit Tests (`./gradlew testDebugUnitTest test`)
- [x] `:core-design`: 5 locked presets exist, OLED True Black `#000000`, high-contrast text/key verification
- [x] `:core-data`: `KeyboardConfig` bounds clamping & Direct Boot safety contract
- [x] `:ime-service`: `EditorSecurityGuard` password/web-password/number-password/incognito/regular fields
- [x] `:ime-service` (Phase 1): `ShiftStateMachine`, `KeyboardLayoutEngine` (QWERTY/`?123`/`=\<`/hit-test/`imeOptions` including `IME_FLAG_NO_ENTER_ACTION`), `SpacebarCursorController`
- [x] `:app`: Package ID metadata verification

## 3. Automated Quality, Lint & Security Gate
- [x] `./gradlew lint` — 0 errors across all Android modules
- [x] Merged `AndroidManifest.xml` — ZERO `INTERNET` / `ACCESS_NETWORK_STATE` / `READ_CONTACTS`
- [x] 16 KB page-size alignment — `zipalign -c -P 16 -v 4` passes (`Verification successful`)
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
