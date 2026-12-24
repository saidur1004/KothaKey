# KothaKey — Research Notes

## 1. Toolchain & Platform Baseline (Verified 2026-12-25)

- **AGP 9.1.1 + Gradle 9.3.1:**
  - AGP 9.x enables **built-in Kotlin** by default (`android.builtInKotlin=true`). Do **not** apply `org.jetbrains.kotlin.android` in Android modules.
  - Strict public DSL interfaces (legacy `BaseExtension` internals removed).
  - Pure Kotlin/JVM modules apply `java-library` + `org.jetbrains.kotlin.jvm` (`2.3.10`).
  - Compose uses `org.jetbrains.kotlin.plugin.compose` matched to Kotlin `2.3.10`.
  - **AGP 9.1 + KSP Discovery:** KSP `2.2.10-2.0.2` failed with `Using kotlin.sourceSets DSL to add Kotlin sources is not allowed with built-in Kotlin`. Upgraded cleanly to **Kotlin `2.3.10` + KSP `2.3.6`** (no workaround flags needed!).
- **Google Play 2026 Target SDK:**
  - Apps submitted after August 31, 2026 must target **Android 16 (API 36)**.
- **Mandatory Edge-to-Edge (Android 16):**
  - The legacy opt-out (`windowOptOutEdgeToEdgeEnforcement`) is disabled for apps targeting API 36.
  - Companion app calls `enableEdgeToEdge()` and uses `safeDrawingPadding()`.
  - IME window attaches `WindowInsetsCompat.Type.navigationBars()` listener to pad above gesture pills and 3-button bars.
- **16 KB Memory Page Size:**
  - KothaKey is pure managed Kotlin/JVM with zero custom `.so` binaries.
  - Transitive AndroidX libs (`libandroidx.graphics.path.so`, `libdatastore_shared_counter.so`) were audited with `zipalign -c -P 16 -v 4` and passed (`Verification successful`).
  - `packaging { jniLibs { useLegacyPackaging = false } }` is explicitly set in `:app/build.gradle.kts` to keep all native libs page-aligned.

## 2. Known Open-Source Android IME Pitfalls (HeliBoard / FlorisBoard / Bangla Keyboards)

1. **Jetpack Compose `TextField` Composing / Backspace Bug:**
   - Aggressive batch edits or rapid `deleteSurroundingTextInCodePoints` while a composing region is active can desync Compose's `EditingBuffer`, causing duplicated text or deleted spaces.
   - *Mitigation:* Conservative `SafeInputConnection` wrapper, clear composing cleanly on `onUpdateSelection` jumps, avoid speculative batch mutations during active composing.
2. **Direct Boot / Pre-Unlock Crash:**
   - Accessing standard DataStore or Room files before first device unlock throws `IllegalStateException` if `directBootAware="true"`.
   - *Mitigation:* `DirectBootStorageHelper.isUserUnlocked()` guards every DataStore/Room access and falls back cleanly to in-memory default `KeyboardConfig`.
3. **Multi-Touch `pointerId` & Popup Release Glitches:**
   - Tracking touches by `event.getActionIndex()` causes stuck/ghost keys when a second thumb lifts.
   - *Mitigation:* Always map active touches by `event.getPointerId(index)`. Popup candidate selection will bind strictly to its originating `pointerId`.
4. **Browser & Chat App `InputConnection` Quirks (Chrome / Firefox / WhatsApp / Messenger / AI Chat):**
   - WebViews and rich chat editors occasionally return `null` `InputConnection`, stale cursor offsets, or swallow `setComposingText` updates on rapid switches.
   - *Mitigation:* Null-safe calls wrapped with `runCatching`, cursor state synced via `onUpdateSelection`, explicit fallback on `finishComposingText`.
5. **Bangla Unicode & ZWJ/ZWNJ Traps:**
   - Decomposed `য+়` vs precomposed `য়` (`U+09DF`), `ড+়` vs `ড়` (`U+09DC`), `ঢ+়` vs `ঢ়` (`U+09DD`) break dictionary lookups and backspace consistency.
   - `র‍্য` (`\u09B0\u200D\u09CD\u09AF`) vs `র্য` (`\u09B0\u09CD\u09AF`) requires preserving `ZWJ` explicitly.
   - *Mitigation:* `BanglaUnicodeNormalizer.normalize()` runs NFC + canonical nukta folding while preserving `ZWJ`/`ZWNJ`.
6. **OEM Gesture Bar Padding (Xiaomi HyperOS / Samsung One UI / Realme ColorOS / Infinix):**
   - Some skins report different navigation-bar heights or add an extra IME chevron strip.
   - *Mitigation:* Use `WindowInsetsCompat.Type.navigationBars()` dynamically instead of hardcoded dp heights, and verify on real devices during Phase 5.

## 3. Clean-Room Legal Principle

- Do **not** copy source code or rule files directly from GPL/MPL projects (such as Avro, OpenBangla, HeliBoard, or FlorisBoard).
- Implement KothaKey's phonetic grammar parser and mapping tables as original clean-room Kotlin code.
