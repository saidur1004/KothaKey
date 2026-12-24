# KothaKey — Project Progress & Handoff Log

> Always update this file before pushing to GitHub so any developer or AI agent on another device can resume immediately.

## Snapshot

- **Project:** KothaKey (`io.github.saidur1004.kothakey`)
- **Local Path:** `D:\NativeAppProjects\KothaKey`
- **Remote:** `https://github.com/saidur1004/KothaKey.git` (Public, Proprietary `LICENSE`)
- **Current Version / Milestone Tag:** `0.1.0-alpha01` / Pre-release tag `v0.1.0-alpha.1` (on `dev`)
- **Current Phase:** **Phase 1 — Vertical Slice Custom Canvas IME complete on `dev`** → awaiting real Android phone testing & user approval before merging `dev` → `main`
- **Branches:** Strictly 2 branches — `main` (clean Step A baseline `f8962f0`) and `dev` (Phase 1 implementation)

## Verified Local Environment (2026-12-25)

- **OS:** Windows 11 Pro (`10.0.26300`)
- **CPU:** AMD Ryzen 5 PRO 5650GE (6 cores / 12 threads, Virtualization enabled)
- **RAM:** `13.9 GB` total (`6.1 GB` free)
- **Disk Free:** `C:` `113.6 GB`, `D:` `79.5 GB`
- **JDK / SDK / Gradle:** Temurin JDK `21.0.12.1 LTS`, Android SDK API `34–37` (`compileSdk/targetSdk = 36`, `minSdk = 26`), Gradle `9.3.1`, AGP `9.1.1`, Kotlin `2.3.10`, KSP `2.3.6`

## Completed Work

### Step A — Foundation, KMP Purity & On-Demand CI/CD (on `main` & `dev`)
- Upgraded `:engine-phonetic` `BanglaUnicodeNormalizer.kt` to 100% Pure Kotlin (`commonMain`-clean, zero `java.text.Normalizer`) + cross-platform Golden Test Vectors.
- Added `ACTION_USER_UNLOCKED` Direct Boot transition in `KothaKeyInputMethodService.kt`.
- Added proprietary root `LICENSE`, `.github/workflows/release-android.yml` (on-demand `v*` / `workflow_dispatch`), `.github/workflows/pr-check.yml`, and updated all 8 mandatory docs with KMP Android→Windows(TSF)→macOS(IMK) strategy and Avro-superior phonetic roadmap.

### Step B — Phase 1: Vertical Slice Custom Canvas IME (on `dev` ONLY)
- **Layout & State Engines (`:ime-service`):**
  - `KeyboardLayoutEngine.kt`: English QWERTY (+ optional Number Row with fallback top-row number hints), `?123` Primary Symbols (with `৳` Taka & `।` Dari), `=\<` Secondary Symbols, dynamic density/orientation/height-scale rect calculation with edge-to-edge hit-targets.
  - `ShiftStateMachine.kt`: Single-tap one-shot, double-tap Caps Lock (320ms window), multi-touch Hold-Shift + tap letters, and sentence auto-capitalization.
  - `EnterActionResolver.kt`: Dynamic `imeOptions` (`Search`, `Send`, `Done`, `Next`, `Go`, `Prev`, `Newline`) strictly honoring `IME_FLAG_NO_ENTER_ACTION`.
  - `SpacebarCursorController.kt`: Touch-slop protected horizontal swipe cursor scrubbing that cancels pending space commit.
- **Custom Canvas View & Guards (`:ime-service`):**
  - `KothaKeyCanvasView.kt`: Hardware-accelerated `Canvas` keyboard with zero allocations in `onDraw`, strict `pointerId` multi-touch, FlorisBoard #3361 hysteresis lock on key release, Backspace hold-to-repeat with safe timer cleanup (`UP`/`POINTER_UP`/`CANCEL`/`onFinishInputView`/`onDetachedFromWindow`), instant 5-theme switching (`Light`, `Dark`, `OLED True Black`, `Soft Slate`, `Heritage Minimal`), and Android 16 Edge-to-Edge `WindowInsetsCompat` bottom padding.
  - `KeyPopupPreviewController.kt`: Lightweight floating `PopupWindow` key preview clamped inside keyboard bounds.
  - `KeyboardFeedbackController.kt`: Zero-permission native haptic (`View.performHapticFeedback`) + `AudioManager.playSoundEffect`.
  - `SafeInputConnection.kt`: Compose `OutlinedTextField`/`BasicTextField` & classic `EditText` safe commit, selection-aware `deleteBackward()`, `DPAD_LEFT/RIGHT` cursor steps, and `onUpdateSelection` sync.
- **Companion App (`:app`):**
  - Upgraded `MainActivity.kt` with segmented tabs (**Setup & Sandbox** + **Themes & Controls**), Live Typing Sandbox (Classic multiline `EditText`, Compose multiline `OutlinedTextField`, Password auto-incognito field, Search & Send IME action fields with live trigger log), plus live controls for Number Row, Haptic, Sound, Auto-Cap, Key Shape (`Rounded`/`Pill`/`Classic`/`Borderless`), and Keyboard Height (`80%–130%`).

## Build, Test & Security Verification Log (Phase 1 — 2026-12-25)

- **`./gradlew testDebugUnitTest test lint assembleDebug --no-daemon`:** **BUILD SUCCESSFUL (49s)** — 0 lint errors across all Android modules.
- **Unit Tests:** **27 / 27 passed (0 failures, 0 errors)** across 10 test suites:
  - `:engine-phonetic`: `BanglaUnicodeNormalizerTest` (4/4)
  - `:engine-suggestions`: `SuggestionEngineTest` (1/1)
  - `:core-design`: `KothaKeyThemeSpecTest` (3/3)
  - `:core-data`: `KeyboardConfigTest` (1/1)
  - `:ime-service`: `EditorSecurityGuardTest` (4/4), `EnterActionResolverTest` (2/2), `KeyboardLayoutEngineTest` (4/4), `ShiftStateMachineTest` (4/4), `SpacebarCursorControllerTest` (3/3)
  - `:app`: `AppMetadataTest` (1/1)
- **KMP Purity Audit:** **PASS** — zero `java.*` or `android.*` imports in `:engine-phonetic` or `:engine-suggestions`.
- **Merged Manifest Permission Audit:** **PASS** — ZERO `INTERNET`, ZERO `ACCESS_NETWORK_STATE`, ZERO `READ_CONTACTS`, ZERO `VIBRATE`.
- **Debug APK & 16 KB Alignment:** `app-debug.apk` = `12.67 MB`; `zipalign -c -P 16 -v 4` → **Verification successful (exit 0)**.

## Known Issues / Notes

- Language toggle key (`EN`) currently displays a placeholder strip hint (`"Bangla Phonetic Engine arrives in Phase 2"`) until Phase 2 implements the Clean-Room Avro Phonetic Engine.
- `dev` has NOT been merged into `main` pending physical Android phone testing and explicit user approval.

## Next Step

1. User downloads `v0.1.0-alpha.1` test APK from GitHub Releases and verifies Phase 1 on a physical Android phone.
2. Fix any reported UX/OEM quirks on `dev`, then merge Phase 1 into `main` upon user approval.
3. Begin **Phase 2 — Clean-Room Bangla Phonetic Engine (TDD-first, KMP-clean)** on `dev`.
