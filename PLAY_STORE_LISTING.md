# KothaKey — Google Play Store Listing & Launch Package

## 1. Store Metadata
- **App Title (<=30 chars):** `KothaKey: Bangla Phonetic`
- **Package ID:** `io.github.saidur1004.kothakey`
- **Category:** Tools (or Productivity)
- **Pricing:** Free • Zero Ads • Zero In-App Purchases
- **Privacy Policy URL (GitHub Pages):** `https://saidur1004.github.io/KothaKey/privacy-policy.html` *(Enable GitHub Pages from `main` → `/docs` folder)*

## 2. Short Description (<=80 chars)
- **English:** `Privacy-first Avro-style Bangla phonetic & English keyboard. 0% Internet.`
- **বাংলা:** `অভ্র-স্টাইল ফোনেটিক বাংলা ও ইংরেজি কিবোর্ড — সম্পূর্ণ অফলাইন ও বিজ্ঞাপনমুক্ত।`

## 3. Full Description (English)
**KothaKey** is a fast, modern, privacy-first **Bangla Phonetic (Avro-style) & English keyboard** built from scratch in clean-room native Kotlin — with **ZERO Internet permission** and **ZERO ads**.

**Why KothaKey?**
- **Verifiable 0% Internet Privacy:** KothaKey does not even declare the `INTERNET` or `RECORD_AUDIO` permission. Your messages, passwords, and clipboard stay strictly on your device.
- **Avro-Style Bangla Phonetic + Casual-Roman Smart Suggestions:** Type naturally (`amra` → আমরা, `hothat` → হঠাৎ, `chad` → চাঁদ, `dukkho` → দুঃখ, `brahmonbaria` → ব্রাহ্মণবাড়িয়া) without constantly hunting for Shift or symbols. Accurate Unicode NFC & `র‍্য`/`র্য` handling.
- **Zero-Regret Instant Word Toggle:** Typed `hello`, `office`, or `pdf` in Bangla mode? Tap the 1-tap `EN` chip without deleting.
- **Visual Juktakkhor Drawer (`যুক্ত`):** 57 common Bangla conjuncts (`ক্ষ`, `জ্ঞ`, `র‍্য`, `হ্ম`, `ঞ্জ`...) with phonetic hints.
- **OTP-Safe Clipboard & Quick Snippets:** Automatically skips Android 13+ sensitive clips and OTP/PIN codes, auto-expires unpinned clips, and converts `0–9 ↔ ০–৯` in one tap.
- **550+ Offline Emojis with Bangla/English Search:** Search `হাসি`, `hashi`, `ভালোবাসা`, `দেশ`, or `love` right inside the keyboard.
- **Everyday Productivity:** Inline offline calculator (`=২৫০*৪+১০০` → `১১০০`), offline date chips (`আজ`/`today`), 1-tap `১২৩↔123` digits, Per-App Language Memory, and Cloud-Free Local JSON Backup.
- **Premium Theme Studio & Material You:** Light, Dark, OLED True Black, Soft Slate, Heritage Minimal, Android 12+ Material You, plus custom colors, borders, opacity, gap, radius, and Bangla/English font balance.

## 4. Full Description (বাংলা)
**KothaKey (কথাকী)** একটি আধুনিক, দ্রুতগতির এবং সম্পূর্ণ প্রাইভেসি-ফার্স্ট **অভ্র-স্টাইল বাংলা ফোনেটিক ও ইংরেজি কিবোর্ড** — কোনো `INTERNET` পারমিশন ছাড়াই এবং সম্পূর্ণ বিজ্ঞাপনমুক্ত।

- **১০০% অফলাইন নিরাপত্তা:** অ্যাপে `INTERNET` বা `RECORD_AUDIO` পারমিশনই নেই। Password/OTP ফিল্ডে স্বয়ংক্রিয় Auto-Incognito চালু হয়।
- **সহজ ফোনেটিক বাংলা ও স্মার্ট সাজেশন:** Shift না চেপেই `amra` → আমরা, `hothat` → হঠাৎ, `chad` → চাঁদ, `dukkho` → দুঃখ, `brahmonbaria` → ব্রাহ্মণবাড়িয়া।
- **যুক্তবর্ণ ড্রয়ার (`যুক্ত`):** ৫৭টি বহুল ব্যবহৃত যুক্তবর্ণ ও ফোনেটিক হিন্ট।
- **OTP-সেফ ক্লিপবোর্ড ও কুইক স্নিপেট:** ওটিপি/পিন অটো-স্কিপ, ১-ট্যাপ `০–৯↔0–9` কনভার্টার এবং অটো-এক্সপায়ার।
- **৫৫০+ অফলাইন ইমোজি সার্চ:** কিবোর্ডের ভেতর থেকেই `হাসি`, `ভালোবাসা`, `দেশ` লিখে ইমোজি খুঁজুন।
- **প্রিমিয়াম থিম স্টুডিও ও Material You:** ৬টি প্রিসেট, কাস্টম কালার, বাংলা-ইংরেজি ফন্ট ব্যালেন্স এবং ক্লাউড ছাড়াই লোকাল JSON ব্যাকআপ।

## 5. Google Play Data Safety Form Answers
- **Does your app collect or share any of the required user data types?** → **No**
- **Is all user data collected encrypted in transit?** → N/A (Zero data collected or transmitted)
- **Data deletion:** Users can clear all local on-device data via *Vault & Privacy → Panic Clear Local Data* or uninstalling.
- **Content Rating:** Everyone / PEGI 3 (Utility keyboard, no user-generated public feeds, no ads, no IAP).

## 6. Graphics & Closed Testing Checklist
- **App Icon:** 512 × 512 px PNG (32-bit, matching `ic_launcher_foreground` + dark obsidian background).
- **Feature Graphic:** 1024 × 500 px PNG (Dark/Teal high-contrast KothaKey banner: `"Bangla Phonetic • 0% Internet • Ad-Free"`).
- **Phone Screenshots (min 4, 1080×2220 or 1080×1920):**
  1. Bangla Phonetic typing + Casual-Roman suggestions & Instant EN Toggle
  2. Visual Juktakkhor Drawer (`ক্ষ`, `জ্ঞ`, `র‍্য`) + Quick Access Toolbar
  3. Offline Bilingual Emoji Search (`হাসি`/`ভালোবাসা`/`দেশ`)
  4. Premium Theme Studio + OLED True Black / Heritage Minimal / Material You
  5. Vault & Privacy Center (`0% Internet`, OTP-Safe Clipboard, Local JSON Backup)
- **Play Console Closed Testing (Personal Accounts Requirement):** Recruit **12+ opted-in testers** continuously for **14 days** across Samsung One UI, Xiaomi HyperOS, Realme/OPPO ColorOS, Infinix/Tecno (Transsion), and Pixel devices testing WhatsApp, Messenger, Chrome, Firefox, Banking/OTP fields, and Voice Handoff.
