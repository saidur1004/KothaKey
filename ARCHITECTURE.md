# KothaKey — System Architecture & KMP Cross-Platform Strategy

## 1. 6-Module Clean Architecture (Android-First, KMP-Ready)

```text
KothaKey
├── :engine-phonetic       (Pure Kotlin, commonMain-clean) → Clean-room Avro-compatible parser, Pure-Kotlin NFC/ZWJ normalizer, Golden Test Vectors
├── :engine-suggestions    (Pure Kotlin, commonMain-clean) → Offline dictionary, KKLX binary lexicon reader, Bangla suffixes, Casual-Roman skeleton, Offline Emoji catalog, KMP AI Contract & AiSafetyPolicy (zero network/SDK)
├── :tools-lexicon-builder (Dev-only JVM CLI, NOT in APK)  → Permissive-license-enforcing KKLX binary lexicon compiler (<=2.5 MB budget)
├── :core-design           (Android Library → future KMP)  → Theme palettes (ARGB Long), key shape specs, layout visual tokens
├── :core-data             (Android Library)               → DataStore (@Volatile snapshot), DirectBootStorageHelper, Room v2 (explicit MIGRATION_1_2), ClipboardPrivacyGuard
├── :ime-service           (Android Library)               → InputMethodService, Fixed-Height KothaKeyImeHostView, Lazy Panels, Custom Canvas View, VoiceBridgeActivity
└── :app                   (Android Application)           → Jetpack Compose + Material 3 Settings, Live Typing Sandbox, Snippets Vault & Privacy Center
```

### Process Architecture & Memory Profile (Verified on 16 KB AVD)
- **Single-Process Architecture Retained:** KothaKey intentionally avoids `android:process=":ime"` to eliminate Room/DataStore multi-process corruption risks.
- **Measured Standalone IME PSS (Companion App force-stopped, R8 Non-Debuggable Release/Benchmark Build):**
  - **Idle:** **`30.3 MB`** (`31,031 KB`; Java Heap `5.2 MB`, Native Heap `17.4 MB`)
  - **Active (lazy panels + 560+ emojis + 3,022-word `KKLX` lexicon loaded):** **`33.6 MB`** (`34,425 KB`; Java Heap `4.9 MB`, Native Heap `21.5 MB`)
  - Hidden lazy panels and emoji glyph caches are released cleanly on `onTrimMemory()`.

### Future Optional AI Add-on Boundary (See `AI_ROADMAP.md`)
- Core `io.github.saidur1004.kothakey` stays permanently **Zero-`INTERNET` & Zero-AI-SDK** (`NoOpAiAssistantProvider` default).
- Future AI runs strictly **out-of-process** via a separate signature-verified optional Add-on APK (`io.github.saidur1004.kothakey.ai`) using AIDL/Binder, plugging into `KothaKeyImeHostView`'s locked fixed-height `AI_ASSISTANT` panel state (`KEYBOARD | JUKTAKKHOR | EMOJI | CLIPBOARD | SNIPPETS | TOOLS | HELP | AI_ASSISTANT`) with mandatory `AiSafetyPolicy`, Preview-Diff (`Replace` / `Insert Below` / `Cancel`), and 1-tap `Undo`.

### Strict Dependency & KMP Purity Rules
1. **Shared Core (`commonMain`-clean):** `:engine-phonetic` and `:engine-suggestions` must **never** import `android.*` or JVM-exclusive APIs (`java.text.Normalizer`, `java.io.File`, `java.util.Locale`, `String.format`). Enforced automatically by `.github/workflows/pr-check.yml`.
2. **Design Token Decoupling:** `:core-design` stores colors as raw ARGB `Long` primitives so both Custom `Canvas` (Android), Compose (`:app`), and future Desktop UI layers can share identical theme tokens.
3. **Zero Compose Inside IME:** `:ime-service` never depends on `:app` or Jetpack Compose.

---

## 2. Cross-Platform KMP + OS-Specific IME Host Blueprint

**Target Sequence:** `Android (v1.0–v1.5)` → `Windows PC (v2.0)` → `macOS (v2.5)`

KMP shares the **phonetic engine, suggestion engine, user dictionary JSON format, theme specs, and Golden Test Vectors**, while each OS uses its native low-level IME host:

| Platform | Shared KMP Artifact | Native OS IME Host | Candidate / Settings UI |
| :--- | :--- | :--- | :--- |
| **Android (Current)** | JVM/Android Kotlin modules | `InputMethodService` + Custom `View`/`Canvas` | Jetpack Compose + Material 3 (`:app`) |
| **Windows PC (Planned)** | Kotlin/Native `mingwX64` C-ABI DLL (zero JVM overhead) | Native C++ / COM **Text Services Framework (TSF)** (`ITfTextInputProcessorEx`) | Lightweight Win32/Direct2D caret-near candidate popup + tray/settings app |
| **macOS (Planned)** | Kotlin/Native Apple `XCFramework` (`macosArm64` + `macosX64`) | Swift/Obj-C **InputMethodKit** (`IMKInputController`) | AppKit/SwiftUI caret-near candidate window + signed `.app` bundle (built via Mac or GitHub Actions `macos-latest`) |

### Cross-Platform Consistency Guarantees
- **Versioned Phonetic Rule Spec:** All platforms consume the exact same clean-room phonetic grammar definition.
- **Shared Golden Test Vectors:** Identical input-to-output test tables run across JVM, `mingwX64`, and Apple targets so a keystroke sequence produces byte-for-byte identical Bangla Unicode everywhere.
- **Offline Local JSON Sync:** Users will be able to export/import personal dictionary & Quick Snippets as local JSON files across Android, Windows, and macOS with zero cloud servers.

---

## 3. Why Hybrid Rendering on Android (Canvas IME + Compose App)?

- **IME (`InputMethodService`)**: Hardware-accelerated custom Android `View`/`Canvas`.
  - Low idle RAM footprint (`~25–45 MB`), fast cold start, zero Compose recomposition/GC pauses during rapid two-thumb typing.
  - Predictable `WindowInsetsCompat` padding for Android 16 mandatory edge-to-edge gesture bars.
- **Companion App (`:app`)**: Jetpack Compose + Material 3.
  - Rapid UI iteration for Onboarding, Live Typing Sandbox, Theme Studio, and Phonetic Cheat-Sheet.

---

## 4. Zero-Latency Config Sync (`DataStore` → `@Volatile` Snapshot)

`DataStore` reads are asynchronous (`Flow`), whereas keystroke rendering and haptics must be **synchronous and non-blocking**:
1. `KothaKeyInputMethodService.onCreate()` checks `DirectBootStorageHelper.isUserUnlocked(context)`.
2. If unlocked, it observes `KeyboardPreferencesRepository.configFlow` on `serviceScope`. If booted locked (Direct Boot), it waits for `Intent.ACTION_USER_UNLOCKED` before attaching DataStore.
3. Every emission updates `@Volatile var currentSnapshot: KeyboardConfig` and notifies `KothaKeyCanvasView`.
4. Every touch event reads `currentSnapshot` directly from memory — zero disk I/O per keystroke.

---

## 5. Input & Composition State Machine

```text
IDLE ──(phonetic key)──▶ COMPOSING ──(space / enter / punctuation / cursor jump)──▶ IDLE (commit)
  │                          │
  │                          ├──(backspace)──▶ unwind last Roman char → re-transliterate (or IDLE if empty)
  │                          └──(Instant Word Toggle chip)──▶ flip Bangla ↔ raw Roman English → IDLE
  └──(sensitive EditorInfo)──▶ INCOGNITO_ASCII (no composing, no learning, no clipboard capture)
```

### Built-In IME Bug Guards
1. **Direct Boot Safety:** `directBootAware="true"` + `UserManager.isUserUnlocked` gating + `ACTION_USER_UNLOCKED` transition.
2. **Compose `TextField` Composing/Backspace Guard:** `SafeInputConnection` avoids aggressive speculative batch edits, syncs against `onUpdateSelection`, and handles selected-text deletion cleanly via `KEYCODE_DEL` when a non-empty selection exists.
3. **Multi-Touch `pointerId` & FlorisBoard #3361 Guard:** All touches are keyed strictly by `event.getPointerId(index)`. Popup key preview locks the selected key with release hysteresis so lifting a finger never accidentally switches to a neighboring key.
4. **Hold-to-Repeat Timer Safety:** Backspace repeat callbacks cancel deterministically on `ACTION_UP`, `ACTION_POINTER_UP`, `ACTION_CANCEL`, `onFinishInputView`, and `onDetachedFromWindow`.
5. **Spacebar Swipe Cursor Guard:** Once horizontal drag exceeds touch slop, pending space commit is cancelled and cursor steps smoothly left/right.
6. **Android 16 Mandatory Edge-to-Edge:** `ViewCompat.setOnApplyWindowInsetsListener` dynamically applies `WindowInsetsCompat.Type.navigationBars()` bottom padding.
