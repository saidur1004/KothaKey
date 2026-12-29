# KothaKey — Testing Checklist

> Note: KothaKey is a native Android IME (with future KMP Desktop targets). Use **JUnit**, **Golden Test Vectors**, **Compose UI Test**, **UI Automator / ADB**, and real Android devices — never browser-only Playwright tests.

## 1. Cross-Platform Shared Core Tests (`commonMain`-clean)
- [x] `:engine-phonetic`: Pure-Kotlin NFC normalization (`য়`/`ড়`/`ঢ়`, `ো`/`ৌ`), `র‍্য` (ZWJ) vs `র্য` (Ref), `ZWNJ`, `ৎ`/`ঃ`/`ঁ`, Golden Test Vectors
- [x] `:engine-phonetic` (Phase 2): 891 cross-platform Golden Phonetic Vectors (`golden_phonetic_vectors.json`: conjuncts, kar-phala, context rules, `র‍্য`/`র্য`, `ৎ`/`ঃ`/`ঁ`/`ং`, digits/punct) + Smart Phonetic Backspace + `BanglaGraphemeSplitter` + `<1ms` benchmark (~0.001ms avg)
- [x] `:engine-suggestions` (Phase 3 & 4): Casual-Roman Skeleton, Ambiguity pairs, Instant Word Toggle, Personal Memory boost, Offline Bigrams, URL/Email/`@mention`/`#hashtag`/IP/`localhost` guard, Inline Calculator (including Bengali digits & `0.1+0.2=0.3`), Offline Date chips (`aj`/`gotokal`/`agamikal`), `KKLX` binary lexicon round-trip & corrupt-byte safety, Bangla suffix expansion (`-গুলো`/`-রা`/`-এর`/`-তে`/`-টা`/`-ই`), and Bilingual Offline Emoji Search + `isGlyphSupported` filter
- [x] `:tools-lexicon-builder` (Phase 4): License gate (allows `CC0`/`MIT`/`Apache-2.0`/`CC-BY`, rejects `GPL`/`MPL`/`CC-BY-SA`), NFC normalization, deduplication, and `KKLX` round-trip

## 2. Android IME, Compose UI, Robolectric & Real SQLite Unit Tests (`./gradlew testDebugUnitTest test` — 131/131 Passed)
- [x] `:core-design`: 6 harmonized tonal presets + `KothaKeyAppColorsTest` (WCAG AA `>= 4.5:1`), OLED True Black `#000000`, `ThemeContrastHelperTest` verifying WCAG 2.1 `>= 4.5:1` (`>= 5.0:1` on `বাং করি`/`EN` chips) across all 6 presets & custom Studio swatches
- [x] `:core-data`: Real Robolectric `ShadowUserManager` `DirectBootGuardTest` (all 5 repos + unlock recovery), real Android Native SQLite `KothaKeyDatabaseMigrationTest` (`v1→v2` data preservation), `ClipboardPrivacyGuardTest`, `KeyboardConfigTest` (`85%–150%`), and `Phase5FeaturesTest` (including malformed `appThemeMode`/`themeId`/`keyShapeStyle` backup fallback)
- [x] `:ime-service`: `ComposingSyncGuardTest` + `KothaKeyImeServiceRegressionTest` (WhatsApp `Ki kori` Send/clear + Chrome Incognito Bangla Phonetic + Password lock), `SafeInputConnectionEditTest`, `EditorSecurityGuardTest`, `ImePanelAndVoiceTest`, `KeyboardLayoutEngineTest`, `ShiftStateMachineTest`, `SpacebarCursorControllerTest`, `UndoStateTrackerTest`, and `VoiceBridgeActivityTest` (locales, rotation guard, empty/network/no-match/cancel errors, target-app mismatch paste-chip fallback, all 27 vector icons)
- [x] `:app`: Compose UI Robolectric tests (`KothaKeyComponentsTest`, `TryScreenTest`, `ThemesScreenTest`, `TypingScreenTest`, `SavedScreenTest`, `KothaKeyDialogsTest` covering Light/Dark, EN/BN, `fontScale 1.3–1.5`, `360dp`, `w800dp` Tablet, validation, keyboard-open dialog & Settings fallback)
- [x] `:engine-suggestions`: `IncognitoAndPrefixRankingTest`, `AiContractTest`
- [x] `:tools-lexicon-builder`: License gate (`CC0`/`MIT`/`Apache-2.0`/`CC-BY` allowed; `GPL`/`MPL`/`CC-BY-SA` rejected) + `3,022`-entry `KKLX` seed load benchmark (`< 50ms`)

## 3. Automated Quality, Lint, Multi-Screen 16 KB AVD E2E & Release Gate (`v0.5.0-rc.2`)
- [x] `./gradlew lint` — 0 errors across all Android modules
- [x] Merged `AndroidManifest.xml` (BOTH Debug & Release) & `aapt2` on R8 Release APK — ZERO `INTERNET` / `ACCESS_NETWORK_STATE` / `RECORD_AUDIO` / `VIBRATE` / `READ_CONTACTS`; `versionCode=10`, `versionName=0.5.0-rc.2`; `KothaKeyInputMethodService` `labelRes=0x7f0a0000` resolves strictly to `"KothaKey"` in default & `bn` locales; `ic_kothakey_logo` preserved (permanent CI guard added)
- [x] 16 KB page-size alignment — `zipalign -c -P 16 -v 4` PASS (`EXIT=0`) on Debug (`12.95 MB`), R8 Release Unsigned (`1.96 MB`), and R8 Benchmark (`1.97 MB`) APKs; R8 AAB `4.45 MB`
- [x] 16 KB AVD E2E on R8 non-debuggable `app-benchmark.apk`: All 4 redesigned Companion screens + all 4 unified dialogs + Light/Dark/OLED/Soft Slate/Heritage vector IME + `বাং করি` contrast + 15-tile `>` Tools + Juktakkhor/Emoji/Clipboard/Help + `fontScale 1.3` + Portrait/Landscape insets clearance + Standalone IME in Settings Search (**`29.15 MB` Idle / `29.70 MB` Active PSS**, `gfxinfo` p50 `65ms` / p99 `69ms` on SwiftShader CPU, **`0` KothaKey logcat errors**)
- [x] KMP purity (`0` violations), Zero Compose in `:ime-service`/`:core-design` (`0` violations), and Git secret/hygiene audit (`0` leaks; `design_refs/` untracked)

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

## 5. Future AI Assistant Contract, Safety & Anti-Overflow Test Matrix (Phase 6A–6C)
- [x] **KMP Shared Contract & `AiSafetyPolicy` Unit Tests (`AiContractTest`, zero network/SDK):**
  - Blocks Password, Incognito (`NO_PERSONALIZED_LEARNING`), Direct Boot locked, missing explicit user tap, empty/oversized (`>2,000` chars), and OTP/PIN/Card/JWT/API-key payloads
  - Approves explicit-tap normal text requests across all 6 `AiTaskType` modes
  - Sanitizes Bangla AI outputs via `BanglaUnicodeNormalizer.normalize()` (`য+়`→`য়`, `ে+া`→`ো`, preserves `র‍্য` ZWJ)
  - Verifies `NoOpAiAssistantProvider` returns `AiError.AddonNotInstalled` with zero network calls
- [ ] **Phase 6A+ IPC & Signature Verification Tests:** Verify AIDL binding rejects mismatched/untrusted signing certificates (`AiError.SignatureMismatch`) and gracefully handles `DeadObjectException` / missing Add-on
- [ ] **Phase 6A+ Fixed-Height `AI_ASSISTANT` UI Matrix:** Verify zero IME height jump, scrollable Preview-Diff without button clipping at `fontScale 0.85–1.5`, Portrait & Landscape, `LOADING → Cancel / Timeout`, Predictive Back returning to `KEYBOARD`, `onFinishInput()` cancelling in-flight requests, and `onTrimMemory()` releasing panel views
- [ ] **Phase 6A+ Target-Field Mismatch & Undo Guard:** Verify `Replace` degrades safely to `Copy` if host app/field changed mid-request, and 1-tap `↩ Undo` restores original text cleanly
