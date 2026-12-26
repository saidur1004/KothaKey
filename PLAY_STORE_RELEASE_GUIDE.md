# KothaKey — Play Store Release & Signing Guide

> **Security Rule:** NEVER commit `.jks`, `.keystore`, `keystore.properties`, or signing passwords to this public GitHub repository.

## 1. Generate Your Upload Keystore Locally (One-Time)
Store your keystore safely **outside** `D:\NativeAppProjects\KothaKey` (e.g., `C:\Users\<you>\keystores\kothakey-upload.jks`) and back it up securely in an encrypted password manager:

```powershell
keytool -genkeypair -v `
  -keystore "C:\Users\saidu\keystores\kothakey-upload.jks" `
  -storetype PKCS12 `
  -keyalg RSA -keysize 4096 -validity 10000 `
  -alias kothakey_upload
```

## 2. Build a Signed Play Store `.aab` Locally (Environment-Gated)
`app/build.gradle.kts` reads signing credentials strictly from environment variables (zero files on disk inside the repo):

```powershell
$env:KOTHAKEY_KEYSTORE_PATH     = "C:\Users\saidu\keystores\kothakey-upload.jks"
$env:KOTHAKEY_KEYSTORE_PASSWORD = "<your-store-password>"
$env:KOTHAKEY_KEY_ALIAS         = "kothakey_upload"
$env:KOTHAKEY_KEY_PASSWORD      = "<your-key-password>"

.\gradlew.bat bundleRelease assembleRelease --no-daemon
```
Output:
- Signed Play Store Bundle: `app\build\outputs\bundle\release\app-release.aab`
- Signed Release APK: `app\build\outputs\apk\release\app-release.apk`

## 3. Optional GitHub Actions Signed Release Setup
Add these 4 repository secrets in **GitHub → Settings → Secrets and variables → Actions**:
1. `KOTHAKEY_KEYSTORE_BASE64` — Base64 string of `kothakey-upload.jks`
2. `KOTHAKEY_KEYSTORE_PASSWORD`
3. `KOTHAKEY_KEY_ALIAS`
4. `KOTHAKEY_KEY_PASSWORD`

Then decode `KOTHAKEY_KEYSTORE_BASE64` into `$RUNNER_TEMP/upload.jks` inside `.github/workflows/release-android.yml` and pass `KOTHAKEY_KEYSTORE_PATH=$RUNNER_TEMP/upload.jks` during `bundleRelease`.

## 4. Publish Privacy Policy on GitHub Pages
1. Go to **GitHub Repo → Settings → Pages**.
2. Source: **Deploy from a branch** → Branch `main`, folder `/docs`.
3. Verify `https://saidur1004.github.io/KothaKey/privacy-policy.html` loads cleanly and paste that URL into Google Play Console.

## 5. Google Play Console Pre-Flight Checklist
- [ ] Confirm `targetSdk = 36` (Android 16) and `zipalign -c -P 16 -v 4` passes.
- [ ] Confirm `app-release.aab` merged manifest has ZERO `INTERNET`, `RECORD_AUDIO`, `VIBRATE`, `READ_CONTACTS`.
- [ ] Enroll in **Play App Signing** (recommended by Google Play).
- [ ] Complete **Data Safety** (Zero data collected/shared), **Content Rating**, and **Store Listing** from `PLAY_STORE_LISTING.md`.
- [ ] Run **Closed Testing** (12+ testers, 14 days) before promoting to Production.
