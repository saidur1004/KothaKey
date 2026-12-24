# KothaKey — Testing Checklist

> Note: KothaKey is a native Android IME. Do **not** use browser-only tools like Playwright for keyboard verification—use **JUnit**, **Compose UI Test**, **UI Automator / ADB**, and real devices.

## 1. Automated Unit Tests (`./gradlew testDebugUnitTest test`)
- [x] `:engine-phonetic`: NFC normalization, `য়`/`ড়`/`ঢ়` folding, `র‍্য` (ZWJ) vs `র্য` (Ref), passthrough session
- [ ] `:engine-phonetic` (Phase 2): 500+ Bangla words, conjuncts (`ক্ষ`, `জ্ঞ`, `ঞ্জ`, `ক্ষ্ম`), kar-phala, `ৎ`, `ঃ`, `ঁ`, phonetic backspace
- [x] `:engine-suggestions`: Baseline contract test
- [x] `:core-design`: 5 locked presets exist, OLED True Black `#000000`, text/key contrast sanity
- [x] `:core-data`: `KeyboardConfig` bounds clamping
- [x] `:ime-service`: `EditorSecurityGuard` password, web password, number password, incognito flag, regular text
- [x] `:app`: Package ID metadata verification

## 2. Lint & Static Verification (`./gradlew lint`)
- [ ] Zero critical errors across all Android modules
- [ ] Zero unauthorized permissions in merged manifest (no `INTERNET`)
- [ ] Zero unused heavy resources or hardcoded secrets

## 3. Automated Device / ADB / UI Automator Tests (Later Phases)
- [ ] Enable & select KothaKey via `adb shell ime enable/set`
- [ ] Verify typing speed & zero crashes in a Compose `BasicTextField`
- [ ] Verify rotation, split-screen, and IME hide/show lifecycle
- [ ] Verify Password field triggers incognito mode and disables composing

## 4. Manual OEM & App Compatibility Matrix (Phase 5)

### Devices / Android Skins
- [ ] Stock Android / Pixel (API 35/36)
- [ ] Samsung One UI (gesture bar + edge-to-edge)
- [ ] Xiaomi HyperOS / MIUI (vibration + clipboard + bottom padding)
- [ ] Realme / OPPO ColorOS
- [ ] Infinix / Tecno / Itel (low-RAM 3–4 GB behavior)

### Target Apps
- [ ] WhatsApp
- [ ] Messenger
- [ ] Facebook comments
- [ ] Telegram
- [ ] Google Chrome (address bar + HTML form)
- [ ] Firefox (Web composing quirks)
- [ ] AI Chat input boxes (multiline Enter/Send behavior)
- [ ] Banking / Password / OTP fields (incognito verification)
- [ ] Jetpack Compose apps (rapid backspace & composing check)
