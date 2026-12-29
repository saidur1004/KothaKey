# KothaKey — Privacy & Security Policy (Engineering Baseline)

## Core Privacy Guarantees

1. **Zero-Internet & Zero-Audio-Permission Architecture:** Neither `:app` nor `:ime-service` declares `android.permission.INTERNET`, `android.permission.ACCESS_NETWORK_STATE`, `android.permission.RECORD_AUDIO`, or `android.permission.VIBRATE`. Verified automatically both locally and inside `.github/workflows/release-android.yml` & `pr-check.yml`.
2. **Transparent System Voice Handoff:** Tapping the Mic launches the task-isolated, rotation-safe translucent `VoiceBridgeActivity` -> `RecognizerIntent.ACTION_RECOGNIZE_SPEECH` (via `<queries>`) or falls back to an enabled system Voice IME (`switchInputMethod` API 28+ / `setInputMethod` API 26–27). KothaKey never records raw audio; transcripts are staged in-memory via `PendingVoiceCommitStore` (20s TTL, exact target app/field verification, Paste-chip fallback on mismatch, strictly blocked on Password/Sensitive fields, with localized inline error/cancel/timeout feedback). In-app `Try` screen Mic uses `MainActivity`'s isolated `ActivityResult` launcher so third-party chat voice commits never collide.
3. **Zero Ads & Zero Telemetry:** No analytics, ad, billing, or third-party tracking SDKs. Dependencies come strictly from `google()` and `mavenCentral()`.
4. **No Cloud Backup of Typing Data:** `android:allowBackup="false"`, `android:fullBackupContent="false"`, and strict exclusion rules in `app/src/main/res/xml/data_extraction_rules.xml`.
5. **Auto-Incognito on Sensitive Fields (Password vs Incognito Split):**
   - **Real Password/PIN fields** (`TYPE_TEXT_VARIATION_PASSWORD`, `VISIBLE_PASSWORD`, `WEB_PASSWORD`, `NUMBER_VARIATION_PASSWORD`): English ASCII locked, no composing, no suggestions, no clipboard/snippets/voice/learning.
   - **Regular Incognito fields** (`IME_FLAG_NO_PERSONALIZED_LEARNING`, e.g. Chrome Incognito): Bangla Phonetic & `বাং ↔ EN` remain enabled with static offline suggestions (`includePersonalMemory = false`), while personal memory learning/boosts, clipboard history, snippets, recent emojis, voice, and per-app language persistence remain strictly OFF (`Incognito • Learning Off`).
6. **Future Optional AI Privacy Boundary (`AI_ROADMAP.md` & `AiSafetyPolicy`):**
   - Core KothaKey APK will **never** add `INTERNET` permission, cloud SDKs, or API keys.
   - Any future AI capability lives strictly in an optional, separate, **signature-verified AI Add-on APK** (Local-first AICore/quantized model or optional user BYO key stored only in Android Keystore inside the Add-on — never exported in JSON backups).
   - `AiSafetyPolicy` strictly blocks AI on Password, Incognito (`NO_PERSONALIZED_LEARNING`), Direct Boot locked, OTP/PIN/Card/JWT/API-key payloads, and requires **explicit user tap + Preview-Diff + 1-tap Undo** (zero silent background text processing).
7. **OTP-Safe Clipboard Guard:** Clips marked with `ClipDescription.EXTRA_IS_SENSITIVE` (Android 13+) and heuristic-matched OTPs, PINs, payment cards, JWTs, or API tokens (Android 8–12+) are never saved. All clips enforce `\u0000` stripping, UTF-16 surrogate-pair-safe 8 KB truncation, 60-item cap, configurable auto-expiry, and 1-tap Panic Clear with confirmation in `:app`.
8. **Direct Boot Safety & Non-Destructive Room Migrations:** `DirectBootStorageHelper.isUserUnlocked()` gates all 5 local repositories (`Preferences`, `PersonalDictionary`, `Clipboard`, `Snippets`, `RecentEmojis`); Room uses explicit `MIGRATION_1_2` with exported JSON schemas and strictly bans `fallbackToDestructiveMigration()`.
9. **Public Repository Hygiene:** Release keystores, `keystore.properties`, `local.properties`, and `.env` are strictly gitignored. Future production release signing will use GitHub Actions Secrets only.

## Pre-Push Security Audit Checklist

- [x] Merged `AndroidManifest.xml` audited: zero network/contacts/storage permissions
- [x] `settings.gradle.kts` uses `FAIL_ON_PROJECT_REPOS` with `google()` and `mavenCentral()` only
- [x] `git ls-files` audited: zero secrets, keystores, `local.properties`, or unexpected binaries
- [x] `zipalign -c -P 16 -v 4` verified for 16 KB page-size compliance
- [x] Proprietary `LICENSE` file committed at repo root

## Google Play Data Safety Preparation (Phase 5)

- Data collected: **None**
- Data shared with third parties: **None**
- Encryption in transit: Not applicable (zero network transmission)
- All local settings, snippets, and personal word boosts remain strictly in private on-device app storage and are removed upon uninstall.
