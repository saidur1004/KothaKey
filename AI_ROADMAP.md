# KothaKey — AI Assistant Architecture, Privacy ADR & Roadmap (`AI_ROADMAP.md`)

> **Ironclad Principle:** The core `KothaKey` Android APK (`io.github.saidur1004.kothakey`) **NEVER** declares `android.permission.INTERNET`, `android.permission.ACCESS_NETWORK_STATE`, or `android.permission.RECORD_AUDIO`, and **NEVER** bundles heavy LLM SDKs, network clients, or API keys. Every future AI capability is strictly opt-in, isolated, and gated by explicit user tap + `AiSafetyPolicy`.

---

## 1. Target AI Features (Phased Rollout — Post-v1.0)

| Priority | Feature | User Flow & Value | Target Phase |
| :-: | :--- | :--- | :--- |
| **1** | **Smart Grammar & Spell Fix (বাংলা ও ইংরেজি)** | 1-tap sentence cleanup fixing Bangla/English spelling, `।`/`,` punctuation, and grammar with side-by-side diff preview. | **Phase 6A (AI v1)** |
| **2** | **Context-Aware Banglish → শুদ্ধ বাংলা** | Converts natural Romanized Bangla sentences (`ami aj office e late hobe` → `আমি আজ অফিসে দেরি করে পৌঁছাব`) using full sentence meaning, normalized via `BanglaUnicodeNormalizer`. | **Phase 6A (AI v1)** |
| **3** | **Tone Changer & Rewrite** | 1-tap rewrite into `Professional / Office`, `Polite`, `Casual / Friendly`, or `Short Summary` without leaving WhatsApp/Email. | **Phase 6B (AI v1.1)** |
| **4** | **Instant Bangla ↔ English Translation** | Translates draft text `BN → EN` or `EN → BN` right inside the keyboard preview before sending. | **Phase 6B (AI v1.1)** |
| **5** | **Smart Reply Suggestions** | User explicitly copies or selects an incoming message and taps `Smart Reply` → generates 2–3 concise, context-appropriate replies (never auto-reads chat screens!). | **Phase 6C (AI v1.2)** |
| **6** | **Voice-to-Clean-Text** | Takes transcript staged by system `VoiceBridgeActivity`, removes filler words (`umm`, `মানে`, `ইয়ে`), and formats punctuation (`।`, `,`) or clean bullet points. | **Phase 6C (AI v1.2)** |

---

## 2. ADR-001: Preserving Zero-Internet Core APK While Enabling Optional AI

### Problem Statement
Adding an HTTP client, cloud LLM SDK, or `INTERNET` permission directly into `io.github.saidur1004.kothakey` would immediately destroy KothaKey's flagship Zero-Internet privacy guarantee and Play Store Data Safety ("No data collected / No network permission") badge, while bloating APK size and idle IME RAM.

### Options Evaluated

| Option | Mechanism | Core APK Zero-`INTERNET`? | APK Size / IME RAM Impact | Pros | Cons / Constraints |
| :--- | :--- | :---: | :--- | :--- | :--- |
| **Option A — Separate Optional AI Companion Add-on APK** (`io.github.saidur1004.kothakey.ai`) | Core IME binds to optional Add-on via **signature-verified AIDL/Binder** (or explicit signed Intent) using `PackageManager` signing certificate verification (`GET_SIGNING_CERTIFICATES`). | **YES (100%)** | Core APK `+0 MB`, IME Idle RAM `+0 MB` | Core keyboard remains provably offline; users who want pure offline never install the Add-on; Add-on process is OS-isolated from IME crashes/OOM. | Requires installing a second companion plugin APK (Play Store / GitHub Release) and signature verification handshake. |
| **Option B — On-Device Local Model** (Android AICore / Gemini Nano OR user-downloaded quantized GGUF/MediaPipe model inside Add-on) | Runs inference locally on NPU/GPU/CPU with zero cloud traffic. | **YES (100%)** | Core APK `+0 MB` if hosted in Add-on or AICore system service. Model storage `0.8–2.5 GB` (user-downloaded). | Complete offline privacy even during AI use; zero API token cost; works on flights / poor mobile networks. | Hardware gated: AICore limited to flagship devices (Pixel/Samsung S-series); local quantized Bangla quality varies; requires strict RAM/storage/battery gates (`>=6 GB` RAM, `>=2 GB` free disk, battery `>=20%` or charging, thermal throttle check). |
| **Option C — Optional BYO API Key** (User's own Gemini / OpenAI / Anthropic / OpenRouter key) | Hosted **exclusively inside the separate AI Add-on** (Android) or Desktop plugin (Windows/macOS). Key encrypted in Android Keystore / OS Keychain. | **YES (100%)** *(only if isolated in Add-on!)* | Core APK `+0 MB`, zero server infra cost | Works on ANY budget Bangladeshi Android phone (`2–4 GB` RAM!) with frontier Bangla quality; zero subscription lock-in. | User manages their own API key/billing; requires clear per-tap consent that text leaves device to the user's chosen provider. |

### Locked Decision (Recommended Hybrid Architecture)
1. **Core KothaKey APK (`io.github.saidur1004.kothakey`) stays permanently Zero-`INTERNET`, Zero-`RECORD_AUDIO`, and Zero-AI-SDK.**
2. **Primary Transport = Option A (Signature-Verified Optional AI Companion Add-on APK):**
   - Core IME checks at runtime (via `<queries>` for `io.github.saidur1004.kothakey.ai`) whether the official Add-on is installed AND verifies its **SHA-256 signing certificate digest** matches KothaKey's release signing key before binding AIDL (blocks spoofed third-party APKs!).
3. **Inference Backends Inside the Add-on = Option B (Local First) + Option C (Optional BYO Key):**
   - **Tier 1 (Default when supported):** On-device local model via Android AICore / Gemini Nano or optional user-downloaded quantized pack (subject to device RAM `>=6 GB`, free disk `>=2 GB`, battery `>=20%` or charging, non-throttled thermal state).
   - **Tier 2 (Opt-in for budget phones or advanced Bangla accuracy):** User's own BYO API key stored solely in Android Keystore inside the Add-on (NEVER stored in core KothaKey DataStore, NEVER included in Local JSON Backup exports, NEVER committed to Git).

---

## 3. Strict Security & Consent Gate (`AiSafetyPolicy`)

Every AI call MUST pass `AiSafetyPolicy.evaluate(...)` (implemented as KMP-clean pure Kotlin in `:engine-suggestions`) **before** any text leaves the IME view:

1. **Zero-Exception Sensitive Field Hard Block:**
   - `isPasswordField == true` (`PASSWORD`, `VISIBLE_PASSWORD`, `WEB_PASSWORD`, `NUMBER_PASSWORD`) → **BLOCKED**.
   - `isIncognitoField == true` (`IME_FLAG_NO_PERSONALIZED_LEARNING`, Chrome Incognito, Secret Chats) → **BLOCKED**.
   - `isDirectBootLocked == true` (`!UserManager.isUserUnlocked`) → **BLOCKED**.
   - **Secret / OTP / Payment Pattern Block:** Reuses sensitive-payload heuristics — 4–8 digit standalone OTPs, 13–19 digit payment cards, JWT tokens (`eyJ...`), API keys (`sk-...`, `AIza...`, `ghp_...`) → **BLOCKED** automatically even in normal chat boxes!
2. **Explicit User Tap / Consent Mandatory (`explicitUserTap == true`):**
   - KothaKey **NEVER** invokes AI automatically on keystrokes, never reads background screen text via Accessibility Services, and never sends text silently.
   - First use displays a transparent consent card inside the `AI_ASSISTANT` panel specifying whether inference is **On-Device** or **BYO Cloud Add-on**.
3. **Preview-Diff & 1-Tap Undo (Zero Blind Overwrite):**
   - AI output **NEVER** directly mutates the host app's text field.
   - The `AI_ASSISTANT` panel displays the original snippet vs. proposed output (normalized with `BanglaUnicodeNormalizer.normalize()`), offering:
     - **`Replace`** (only enabled if target `packageName` + `fieldId` + text hash still match!)
     - **`Insert Below`** (appends cleanly with newline)
     - **`Copy`** (safe fallback if host editor lost focus/changed while AI was running)
     - **`Cancel`**
   - Applying `Replace` or `Insert Below` records an `UndoStateTracker` snapshot so the user gets an instant **1-tap `↩ Undo`** chip (auto-cleared on external cursor jump).
4. **Payload Bounds:**
   - Hard max input length: **`2,000` characters** (UTF-16 surrogate-pair safe, strips `\u0000`). Empty/whitespace-only input rejected cleanly.

---

## 4. UI/UX Anti-Overlap, Anti-Overflow & Lifecycle Spec (`AI_ASSISTANT`)

To guarantee zero host-app layout jumps, zero text clipping, and zero memory leaks:

1. **Fixed-Height Panel State Machine (`KothaKeyImeHostView`):**
   - Future state added to `ImePanel`: `KEYBOARD | JUKTAKKHOR | EMOJI | CLIPBOARD | SNIPPETS | TOOLS | HELP | AI_ASSISTANT`.
   - `KothaKeyImeHostView.onMeasure()` locks `subPanelSlot` to `canvasView.measuredWidth × canvasView.measuredHeight`. Opening `AI_ASSISTANT` **never changes IME window height** (zero WhatsApp/Chrome jump).
   - Pure Android View (`AiAssistantPanelView`, **zero Jetpack Compose inside IME**), **lazy-initialized** only on first tap and released in `onTrimMemory()` when hidden.
2. **Deterministic Internal Panel States:**
   - `ACTION_PICKER`: Compact horizontal/2-row action chips (`Fix Grammar`, `Banglish→বাংলা`, `Tone`, `Translate`, `Smart Reply`, `Clean Voice`), all WCAG `>= 4.5:1` via `ThemeContrastHelper`.
   - `LOADING`: Shows active task label, indeterminate progress bar, elapsed timer, and a `48dp` **`Cancel`** button (hard timeout `8,000 ms` local / `12,000 ms` BYO cloud).
   - `RESULT_DIFF`: Inside a `ScrollView` with clamped `fontScale` (`0.85–1.5`) so long Bangla paragraphs scroll smoothly with **zero clipping or button overlap**; sticky bottom action bar (`Replace`, `Insert Below`, `Cancel`, `Retry`) remains always reachable in both Portrait and Landscape (`<= 248dp` cap).
   - `BLOCKED_SENSITIVE`: Clear lock banner explaining why AI is disabled in Password/Incognito/OTP fields + `← Back` button.
   - `ADDON_MISSING / OFFLINE / ERROR`: Clear non-crashing inline guidance with `Retry` / `← Back` (never throws `ActivityNotFoundException` or `DeadObjectException`).
3. **Lifecycle & Predictive Back Safety:**
   - Hardware/gesture **Predictive Back** cancels any in-flight AI request and returns to `ImePanel.KEYBOARD` without dismissing the keyboard.
   - `onFinishInput()`, `onFinishInputView()`, `onWindowHidden()`, and `onDestroy()` immediately cancel pending coroutines/AIDL calls and discard in-memory preview text.

---

## 5. KMP Shared Contract (`commonMain`-clean)

Defined in [AiAssistantContract.kt](file:///D:/NativeAppProjects/KothaKey/engine-suggestions/src/main/kotlin/io/github/saidur1004/kothakey/engine/suggestions/ai/AiAssistantContract.kt) with **zero `java.*`/`android.*` imports** and **zero external dependencies**, ready for reuse across Android (`InputMethodService`), Windows (`TSF` C-ABI), and macOS (`IMKInputController`):

- `AiTaskType`: `GRAMMAR_AND_SPELL_FIX`, `BANGLISH_TO_SHUDDHO_BANGLA`, `TONE_REWRITE`, `TRANSLATE`, `SMART_REPLY`, `VOICE_TO_CLEAN_TEXT`
- `AiTone`: `PROFESSIONAL`, `POLITE`, `CASUAL`, `SHORT_SUMMARY`
- `AiTargetLanguage`: `BANGLA`, `ENGLISH`, `AUTO`
- `AiFieldSecurityContext`: `isPasswordField`, `isIncognitoField`, `isDirectBootLocked`, `targetPackageName`, `targetFieldId`, `originalTextHash`
- `AiSafetyDecision` (`Allowed` | `Blocked(reason)`), `AiSafetyPolicy.evaluate(request)`
- `AiRequest`, `AiResult` (with `AiOutputSanitizer` running `BanglaUnicodeNormalizer.normalize()`), `AiError` (`AddonNotInstalled`, `SignatureMismatch`, `BlockedBySafetyPolicy`, `Offline`, `Timeout`, `Cancelled`, `RateLimited`, `ProviderFailure`)
- `AiAssistantProvider` interface + `NoOpAiAssistantProvider` default (ships in core APK with zero network code).

---

## 6. Risk Register & Mitigations

| Risk | Impact | Concrete Mitigation |
| :--- | :--- | :--- |
| **Network / Model Latency** | Typing feels sluggish or user switches apps mid-request. | Hard cancellation token + `8–12s` timeout + `Cancel` button + target `packageName`/`fieldId`/`textHash` verification before `Replace` (falls back to safe `Copy` if target changed). |
| **Token / API Cost** | Runaway costs for BYO-key users. | Strictly explicit tap only (zero keystroke streaming), `2,000`-char input cap, local-first Option B when device supports it, concise deterministic system prompts. |
| **Hallucination / Wrong Bangla Spelling or Broken Unicode** | Corrupted যুক্তবর্ণ (`র‍্য`/`র্য`), decomposed nukta, or invented facts. | Mandatory **Preview-Diff** (user approves before commit) + automatic `BanglaUnicodeNormalizer.normalize()` post-pass + 1-tap `↩ Undo`. |
| **Host App `InputConnection` Timeout / Detach** | WhatsApp/Chrome detaches or clears field while AI request is running. | Never hold strong `InputConnection` references across async IPC; verify `getTextBeforeCursor` / field identity on commit, or offer safe `Copy` fallback; cancel on `onFinishInput()`. |
| **Malicious Impersonator Add-on APK** | Rogue app registers same intent/service name to intercept text. | Verify Add-on package signing certificate SHA-256 digest via `PackageManager.GET_SIGNING_CERTIFICATES` before binding AIDL; reject mismatches with `AiError.SignatureMismatch`. |
| **IME Memory Spike / OOM** | Local LLM loaded inside IME process kills keyboard on 3–4 GB RAM phones. | Models NEVER run inside `io.github.saidur1004.kothakey` process; run strictly out-of-process in the optional Add-on or Android AICore system service with RAM/thermal gates. |

---

## 7. Phase-Wise Integration Sequence

- **Current (`v0.4.1` / `v0.5.0-rc.1` → `v1.0` Play Store):** Ship **pure offline, zero-AI-bloat KothaKey** with only the KMP-clean `AiAssistantContract` + `AiSafetyPolicy` tests (`0` permissions, `0` SDKs).
- **Phase 6A (`v1.6` — Optional AI Add-on MVP):** Build separate `KothaKey AI Add-on` APK (signature-verified AIDL), `AI_ASSISTANT` fixed-height panel, Preview-Diff & Undo, **Grammar/Spell Fix** + **Banglish → শুদ্ধ বাংলা**, Local-First (AICore) + BYO Key inside Add-on.
- **Phase 6B (`v1.7` — Rewrite & Translation):** Add **Tone Changer** (`Professional`/`Polite`/`Casual`/`Short`) + **Bangla ↔ English Translation**.
- **Phase 6C (`v1.8` — Smart Reply & Voice Cleanup):** Add explicit-tap **Smart Reply** (from copied/selected text) + **Voice-to-Clean-Text** pipeline after `VoiceBridgeActivity`.
- **Phase 7–8 (`v2.0+` Desktop KMP):** Reuse identical `AiAssistantContract` & `AiSafetyPolicy` in Windows TSF and macOS IMK optional local/BYO plugins.
