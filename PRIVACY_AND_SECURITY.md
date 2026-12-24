# KothaKey — Privacy & Security Policy (Engineering Baseline)

## Core Privacy Guarantees

1. **Zero-Internet Architecture:** Neither `:app` nor `:ime-service` declares `android.permission.INTERNET` or `android.permission.ACCESS_NETWORK_STATE`. This is verifiable directly inside the merged manifest and Play Store permissions panel.
2. **Zero Ads & Zero Telemetry:** No analytics, ad, billing, or third-party tracking SDKs.
3. **No Cloud Backup of Typing Data:** `android:allowBackup="false"`, `android:fullBackupContent="false"`, and strict exclusion rules in `res/xml/data_extraction_rules.xml`.
4. **Auto-Incognito on Sensitive Fields:** `EditorSecurityGuard` automatically activates incognito mode (disabling learning, composing, and clipboard capture) on:
   - `TYPE_TEXT_VARIATION_PASSWORD`
   - `TYPE_TEXT_VARIATION_VISIBLE_PASSWORD`
   - `TYPE_TEXT_VARIATION_WEB_PASSWORD`
   - `TYPE_NUMBER_VARIATION_PASSWORD`
   - `IME_FLAG_NO_PERSONALIZED_LEARNING`
5. **Sensitive Clipboard Guard (Phase 4):** Clips marked with `ClipDescription.EXTRA_IS_SENSITIVE` (Android 13+) will never be stored in local clipboard history.
6. **Direct Boot Safety:** `DirectBootStorageHelper` avoids touching credential-encrypted databases until the user has unlocked the device.

## Pre-Push Security Audit Checklist

- [ ] Inspect merged `AndroidManifest.xml` — confirm zero `<uses-permission>` entries beyond system-bound `BIND_INPUT_METHOD` on the service declaration itself.
- [ ] Verify repositories in `settings.gradle.kts` use **only** `google()` and `mavenCentral()` (with `FAIL_ON_PROJECT_REPOS`).
- [ ] Verify zero `.jks`, `.keystore`, `keystore.properties`, `local.properties`, API keys, or unexpected binaries are tracked by Git (`git status` / `git ls-files`).
- [ ] Check dependencies for suspicious or unmaintained artifacts.
- [ ] Verify R8/ProGuard rules keep only required service entry points.

## Google Play Data Safety Preparation (Phase 6)

- Data collected: **None**
- Data shared with third parties: **None**
- Encryption in transit: Not applicable (zero network transmission)
- All preferences, snippets, and personal word boosts remain strictly inside the app's private on-device sandbox and are cleared upon uninstall.
