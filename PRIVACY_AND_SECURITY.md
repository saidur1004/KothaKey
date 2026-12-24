# KothaKey — Privacy & Security Policy (Engineering Baseline)

## Core Privacy Guarantees

1. **Zero-Internet Architecture:** Neither `:app` nor `:ime-service` declares `android.permission.INTERNET` or `android.permission.ACCESS_NETWORK_STATE`. Verified automatically both locally and inside `.github/workflows/release-android.yml` & `pr-check.yml`.
2. **Zero Ads & Zero Telemetry:** No analytics, ad, billing, or third-party tracking SDKs. Dependencies come strictly from `google()` and `mavenCentral()`.
3. **No Cloud Backup of Typing Data:** `android:allowBackup="false"`, `android:fullBackupContent="false"`, and strict exclusion rules in `app/src/main/res/xml/data_extraction_rules.xml`.
4. **Auto-Incognito on Sensitive Fields:** `EditorSecurityGuard` automatically activates incognito mode (disabling learning, composing, and clipboard capture) on:
   - `TYPE_TEXT_VARIATION_PASSWORD`
   - `TYPE_TEXT_VARIATION_VISIBLE_PASSWORD`
   - `TYPE_TEXT_VARIATION_WEB_PASSWORD`
   - `TYPE_NUMBER_VARIATION_PASSWORD`
   - `IME_FLAG_NO_PERSONALIZED_LEARNING`
5. **Sensitive Clipboard Guard (Phase 4):** Clips marked with `ClipDescription.EXTRA_IS_SENSITIVE` (Android 13+) and detected OTPs are never stored in local clipboard history.
6. **Direct Boot Safety:** `DirectBootStorageHelper.isUserUnlocked()` prevents touching Credential-Encrypted DataStore/Room before first unlock; `KothaKeyInputMethodService` listens for `Intent.ACTION_USER_UNLOCKED` to attach preferences safely after unlock.
7. **Public Repository Hygiene:** Release keystores, `keystore.properties`, `local.properties`, and `.env` are strictly gitignored. Future production release signing will use GitHub Actions Secrets only.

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
