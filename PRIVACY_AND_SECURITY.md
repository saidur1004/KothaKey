# KothaKey — Privacy & Security Policy (Engineering Baseline)

## Core Privacy Guarantees

1. **Zero-Internet & Zero-Audio-Permission Architecture:** Neither `:app` nor `:ime-service` declares `android.permission.INTERNET`, `android.permission.ACCESS_NETWORK_STATE`, `android.permission.RECORD_AUDIO`, or `android.permission.VIBRATE`. Verified automatically both locally and inside `.github/workflows/release-android.yml` & `pr-check.yml`.
2. **Transparent System Voice Handoff:** Tapping `🎤` launches the translucent `VoiceBridgeActivity` -> `RecognizerIntent.ACTION_RECOGNIZE_SPEECH` (via `<queries>`) or falls back to an enabled system Voice IME. KothaKey never records raw audio; transcripts are staged in-memory via `PendingVoiceCommitStore` (20s TTL, exact target app/field verification, strictly blocked on Password/Sensitive fields).
3. **Zero Ads & Zero Telemetry:** No analytics, ad, billing, or third-party tracking SDKs. Dependencies come strictly from `google()` and `mavenCentral()`.
4. **No Cloud Backup of Typing Data:** `android:allowBackup="false"`, `android:fullBackupContent="false"`, and strict exclusion rules in `app/src/main/res/xml/data_extraction_rules.xml`.
5. **Auto-Incognito on Sensitive Fields:** `EditorSecurityGuard` automatically activates incognito mode (disabling learning, composing, recent emojis, snippets panel, voice paste, and clipboard capture) on:
   - `TYPE_TEXT_VARIATION_PASSWORD`
   - `TYPE_TEXT_VARIATION_VISIBLE_PASSWORD`
   - `TYPE_TEXT_VARIATION_WEB_PASSWORD`
   - `TYPE_NUMBER_VARIATION_PASSWORD`
   - `IME_FLAG_NO_PERSONALIZED_LEARNING`
6. **OTP-Safe Clipboard Guard:** Clips marked with `ClipDescription.EXTRA_IS_SENSITIVE` (Android 13+) and heuristic-matched OTPs, PINs, payment cards, JWTs, or API tokens (Android 8–12+) are never saved. All clips enforce `\u0000` stripping, UTF-16 surrogate-pair-safe 8 KB truncation, 60-item cap, configurable auto-expiry, and 1-tap Panic Clear with confirmation in `:app`.
7. **Direct Boot Safety & Non-Destructive Room Migrations:** `DirectBootStorageHelper.isUserUnlocked()` gates all 5 local repositories (`Preferences`, `PersonalDictionary`, `Clipboard`, `Snippets`, `RecentEmojis`); Room uses explicit `MIGRATION_1_2` with exported JSON schemas and strictly bans `fallbackToDestructiveMigration()`.
8. **Public Repository Hygiene:** Release keystores, `keystore.properties`, `local.properties`, and `.env` are strictly gitignored. Future production release signing will use GitHub Actions Secrets only.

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
