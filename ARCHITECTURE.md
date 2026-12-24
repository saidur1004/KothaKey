# KothaKey — System Architecture

## 6-Module Clean Architecture

```text
KothaKey
├── :app                 (Android App)     → Compose + M3 Settings, Setup Wizard, Theme Preview, Sandbox
├── :ime-service         (Android Library) → InputMethodService, EditorSecurityGuard, SafeInputConnection, Canvas View
├── :engine-phonetic     (Pure Kotlin/JVM) → Clean-room Avro-style phonetic parser, raw buffer, Unicode normalizer
├── :engine-suggestions  (Pure Kotlin/JVM) → Offline dictionary trie + frequency ranker (depends on :engine-phonetic)
├── :core-data           (Android Library) → DataStore (@Volatile snapshot), Room DB, DirectBootStorageHelper
└── :core-design         (Android Library) → Theme palettes, key shapes, shared color tokens (zero Compose dep)
```

### Dependency Rules
- `:engine-phonetic` and `:engine-suggestions` must **never** depend on Android framework APIs. This enables millisecond-fast JVM unit testing of hundreds of Bangla conjunct edge cases.
- `:core-design` uses raw ARGB `Long` colors so both the `Canvas` IME and Jetpack Compose app share the exact same single source of truth without pulling Compose into `:ime-service`.
- `:ime-service` never depends on `:app` or Jetpack Compose.

## Why Hybrid Rendering (Canvas IME + Compose App)?

- **IME (`InputMethodService`)**: Custom hardware-accelerated Android `View`/`Canvas`.
  - Cold start stays fast even on 3–4 GB RAM devices.
  - Zero Compose recomposition/GC overhead during rapid two-thumb typing.
  - Clean, predictable `WindowInsetsCompat` padding for Android 16 edge-to-edge gesture bars.
- **Companion App (`:app`)**: Jetpack Compose + Material 3.
  - Fast iteration for Settings, Theme Studio, Onboarding, and interactive Phonetic Cheat-Sheet.

## Zero-Latency Config Sync (`DataStore` → `@Volatile` Snapshot)

`DataStore` reads are asynchronous (`Flow`). Keystroke handling on the main thread must be **synchronous and non-blocking**.
1. `KothaKeyInputMethodService.onCreate()` checks `DirectBootStorageHelper.isUserUnlocked(context)`.
2. When unlocked, it collects `KeyboardPreferencesRepository.configFlow` in `serviceScope`.
3. Every emission updates `@Volatile var currentSnapshot: KeyboardConfig` and triggers `keyboardView?.applyPalette(...)`.
4. Keypress paths read `currentSnapshot` directly from memory — zero disk I/O per tap.

## Input State Machine & Safety

```text
IDLE ──(phonetic key)──▶ COMPOSING ──(space / enter / punctuation / tap outside)──▶ IDLE (commit)
  │                          │
  │                          ├──(backspace)──▶ pop raw Roman char → re-transliterate (or IDLE if empty)
  │                          └──(toggle EN chip)──▶ commit raw Roman text → IDLE
  └──(sensitive EditorInfo)──▶ INCOGNITO_ASCII (no composing, no learning, no clipboard capture)
```

### Critical Safeguards
1. **Direct Boot Safety:** `android:directBootAware="true"` is declared so lock-screen fields never crash; credential-encrypted DataStore/Room are gated behind `UserManager.isUserUnlocked`.
2. **`SafeInputConnection`:** Every `InputConnection` call is null-safe, wrapped defensively, and reconciled against `onUpdateSelection(...)`.
3. **Multi-Touch `pointerId`:** `KothaKeyCanvasView` tracks every touch strictly by `event.getPointerId(index)` — never by shifting array index.
4. **Android 16 Edge-to-Edge:** `ViewCompat.setOnApplyWindowInsetsListener` applies `WindowInsetsCompat.Type.navigationBars()` padding to keep bottom-row keys above gesture/3-button navigation bars across OEM skins.
5. **Unicode Normalization:** All phonetic output passes through `BanglaUnicodeNormalizer.normalize()` (NFC + canonical `য়`/`ড়`/`ঢ়` while preserving explicit `ZWJ`/`ZWNJ`).
