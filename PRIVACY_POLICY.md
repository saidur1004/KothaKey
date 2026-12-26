# KothaKey — Privacy Policy (English & বাংলা)

- **App Name:** KothaKey (`KothaKey: Bangla Phonetic`)
- **Package ID:** `io.github.saidur1004.kothakey`
- **Public HTML Version (GitHub Pages ready):** `docs/privacy-policy.html`
- **Effective Date:** December 2026

## 1. Zero-Internet & Zero-Microphone Guarantee
KothaKey **does not request** `INTERNET`, `ACCESS_NETWORK_STATE`, `RECORD_AUDIO`, `VIBRATE`, or `READ_CONTACTS`. All typing, Bangla phonetic transliteration, suggestions, emojis, clipboard management, and theme customization happen 100% offline on your device.

## 2. Local-Only Data & Auto-Incognito
- Stored strictly in private on-device app storage (never backed up to Google Drive via `android:allowBackup="false"`): settings, optional personal word frequency boosts, Quick Snippets, optional recent emojis, per-app language preference, and optional ephemeral/pinned clipboard items.
- **Auto-Incognito:** Password, PIN, OTP, and `IME_FLAG_NO_PERSONALIZED_LEARNING` fields automatically disable learning, composing, recent emojis, snippets, clipboard capture, and voice paste.
- **OTP-Safe Clipboard:** Android 13+ `EXTRA_IS_SENSITIVE` clips and heuristic OTP/PIN/card/token clips are skipped; unpinned clips auto-expire.
- **Local JSON Backup (Optional):** Uses Android SAF with zero storage permissions and excludes Clipboard history by design.
- **Instant Deletion:** Erase any category or all local data anytime via *Vault & Privacy → Panic Clear Local Data*.

## 3. System Voice Input Transparency
Tapping `🎤` delegates speech recognition to your Android device's installed System Speech Provider (e.g., Google Speech Services / OEM Voice IME) via `RecognizerIntent`. KothaKey never accesses the microphone directly. For offline voice typing, install Bangla & English offline voice packs inside your phone's Android Speech settings.

## 4. বাংলা প্রাইভেসি সারাংশ
KothaKey একটি সম্পূর্ণ অফলাইন ও বিজ্ঞাপনমুক্ত বাংলা-ইংরেজি কিবোর্ড। এতে কোনো `INTERNET` বা `RECORD_AUDIO` পারমিশন নেই। আপনার টাইপ করা কোনো লেখা, পাসওয়ার্ড, ওটিপি বা ক্লিপবোর্ড কখনোই কোনো সার্ভারে পাঠানো হয় না। ভয়েস বাটন (`🎤`) চাপলে কেবল আপনার ফোনের সিস্টেম স্পিচ প্রোভাইডার চালু হয়। যেকোনো সময় অ্যাপের **ভল্ট ও প্রাইভেসি** ট্যাব থেকে সব লোকাল ডেটা এক ট্যাপে মুছে ফেলতে পারবেন।
