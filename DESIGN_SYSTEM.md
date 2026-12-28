# KothaKey — Companion App Design System (`DESIGN_SYSTEM.md`)

> **Scope:** Jetpack Compose / Material 3 Companion App (`:app`).
> **Strict Architecture Rule:** `:ime-service` remains pure custom Android `View`/`Canvas` (ZERO Jetpack Compose in `:ime-service`). Theme tokens for the keyboard live in `:core-design` (`KothaKeyColorPalette`, raw `Long` ARGB) and are previewed inside the Companion App without forcing the Companion App chrome to repaint into dark/custom keyboard colors.

---

## 1. Visual Philosophy
- **Brand Anchor:** Harmonized with the HD KothaKey icon — **Royal Cobalt** accent (`#2563EB` Light / `#68A4FF` Dark) on calm, high-legibility tonal surfaces (`Daylight Cool White` & `Midnight Slate`).
- **Tonal Hierarchy (No Heavy Drop Shadows):** Use subtle tonal contrast (`appCanvas` → `surfaceCard` → `surfaceSubtle`) with crisp `1.dp` `borderSubtle` outlines instead of muddy elevation shadows.
- **Privacy Trust First:** Calm green `✓ Offline` / `✓ Works Offline` pill in the top bar and explicit on-device privacy labels — never loud marketing banners.
- **Strict Single-Language UI:** Every string renders in **either** English (`en`) **or** Bangla (`bn`) based on `config.appUiLanguage`. Never ship slashed bilingual headers (`থিম স্টুডিও / Theme Studio`), mixed Latin/Bengali digits, or hardcoded scroll hints.

---

## 2. Companion App Color Tokens (`KothaKeyDesignTokens`)

| Token | Light Mode | Dark Mode | WCAG Role / Usage |
| :--- | :--- | :--- | :--- |
| `appCanvas` | `#F5F7FB` | `#0D131F` | Screen scaffold background |
| `surfaceCard` | `#FFFFFF` | `#151D2B` | Grouped cards & dialog containers |
| `surfaceSubtle` | `#EEF2F8` | `#1D2738` | Tab bar track, input fills, neutral action tiles, empty states |
| `surfaceSelected` | `#E8F0FE` | `#1C3154` | Active tab pill, active tonal highlights |
| `borderSubtle` | `#DFE6F0` | `#263348` | `1.dp` card strokes, dividers, outlined buttons |
| `primary` | `#2563EB` | `#68A4FF` | Primary filled CTAs, checked switches, active chips, sliders |
| `onPrimary` | `#FFFFFF` | `#0B1A33` | Text/icon on `primary` (`>= 4.5:1` verified) |
| `textPrimary` | `#111827` | `#F1F5F9` | Headlines, titles, setting labels |
| `textSecondary` | `#5B6678` | `#94A3B8` | Subtitles, descriptions, helper notes |
| `successBg` | `#E7F7EE` | `#113022` | Offline trust pill, Protected badge, Done step pill |
| `successFg` | `#15803D` | `#4ADE80` | Text & check icon inside success badges |
| `warningBg` | `#FEF3C7` | `#332512` | Pending onboarding step pill |
| `warningFg` | `#B45309` | `#FBBF24` | Pending badge text |
| `infoBg` | `#E8F0FE` | `#1A2B49` | Step numbers (`01`–`03`), Next step pill, `+ Add New` pill |
| `infoFg` | `#1D4ED8` | `#60A5FA` | Info badge text |
| `dangerBg` | `#FEF2F2` | `#2E161A` | `Clear All Data` tile, dialog trash icon circle |
| `dangerBorder` | `#FECACA` | `#5C232A` | Outlined red action borders |
| `dangerSolid` | `#DC2626` | `#DC2626` | Filled destructive Confirm button (`#FFFFFF` text) |
| `dangerFg` | `#DC2626` | `#F87171` | Row `Delete` text action, trash icon |

---

## 3. App Theme Switcher Plan (`System / Light / Dark`)
- **Decoupling Companion App Chrome from Keyboard Theme:**
  - Add `AppAppearanceMode` enum (`SYSTEM`, `LIGHT`, `DARK`, default `SYSTEM`) in `:core-data` (`KeyboardConfig.appAppearanceMode`, backward-compatible default in DataStore + `LocalJsonBackupManager`).
  - `KothaKeyAppTheme` resolves `darkTheme = when (mode) { SYSTEM -> isSystemInDarkTheme(); LIGHT -> false; DARK -> true }` and maps `KothaKeyDesignTokens` into Material 3 `lightColorScheme` / `darkColorScheme` + edge-to-edge `SystemBarStyle`.
  - Meanwhile, **Keyboard Theme Presets & Theme Studio** (`KothaKeyColorPalette` via `DynamicThemeResolver.resolve(...)`) drive ONLY the **Live Keyboard Preview**, **Preset Cards**, and the **real `:ime-service` Canvas**!
  - Users can switch `System / Light / Dark` from **Typing → App Appearance** (and optionally a compact header icon button).

---

## 4. Typography & Bangla-English Line-Height Spec

| Style Role | Font Size | Weight | Line Height (EN) | Line Height (BN — Safe for Matra/Kar/Fola) |
| :--- | :--- | :--- | :--- | :--- |
| `brandTitle` | `20.sp` | Bold | `24.sp` | `26.sp` |
| `screenTitle` | `18.sp` | Bold | `24.sp` | `26.sp` |
| `cardTitle` | `15.5.sp` | SemiBold | `21.sp` | `23.sp` |
| `itemTitle` | `14.sp` | Medium | `20.sp` | `22.sp` |
| `body` | `13.sp` | Normal | `19.sp` | `21.sp` |
| `caption` / `subtitle` | `12.sp` | Normal | `17.sp` | `19.sp` |
| `pillLabel` / `tabLabel` | `12.sp` | SemiBold | `16.sp` | `18.sp` |

- **Digit Localization Helper:** `formatUiDigits(value: Int | String, isBangla: Boolean)` converts `0–9` ↔ `০–৯` consistently across counts, percentages, and step badges when `appUiLanguage == "bn"`.

---

## 5. Spacing, Corner Radii & Touch Targets
- **Horizontal Screen Padding:** `16.dp` (Phone), max content width `640.dp` centered on Tablet / Landscape (`width >= 600.dp`).
- **Vertical Section Gap:** `14.dp` between cards, `12.dp` between internal rows.
- **Card Padding:** `16.dp` all sides.
- **Corner Radii:**
  - Dialogs: `24.dp`
  - Primary Cards: `18.dp`
  - Segmented Tab Bar Container: `16.dp` (inner selected pill: `12.dp`)
  - Input Fields & Action Tiles: `12.dp`
  - Primary/Outlined CTA Buttons & Chips: `12.dp` (or `999.dp` pill for status badges, `+ Add New`, and Dialog actions)
- **Touch Targets:** Minimum `48.dp × 48.dp` accessible hit area on every interactive button, switch row, delete action, and tab item.
- **Font Scale Safety (`0.85f..1.50f`):** Never lock text containers to fixed `height(...)`; use `heightIn(min = ...)` and `FlowRow` / stacked chip headers so large system fonts wrap cleanly without overlapping or clipping.

---

## 6. Shared Compose Component Library (`app/src/main/kotlin/.../ui/components/`)
1. `KothaKeyTopBar`: App logo + title + single-language subtitle + `✓ Offline` pill + `বাংলা`/`EN` toggle + optional compact `System/Light/Dark` cycle button.
2. `KothaKeySegmentedTabBar`: 4-tab single-language pill bar (`Setup`/`শুরু` or `Try`/`টাইপ`, `Themes`/`থিম`, `Typing`/`টাইপিং`, `Saved`/`সেভ করা`).
3. `TonalCard`: Standard `18.dp` rounded `surfaceCard` with `1.dp` `borderSubtle` and `16.dp` padding.
4. `SectionHeader`: Screen/card title + optional subtitle + optional trailing action (`Reset`, `See all >`, `+ Add New`, `Clear All`).
5. `StatusBadge`: Semantic pill (`Success`, `Warning`, `Info`, `Danger`) with `>= 4.5:1` WCAG contrast.
6. `SettingSwitchRow`: Accessible `minHeight = 56.dp` title/subtitle + Material 3 cobalt `Switch` + optional hairline divider.
7. `OptionChipGroup`: Stacked title + responsive `FlowRow`/`Row` of selectable chips (localized labels).
8. `StudioSliderRow`: Label + formatted value pill + cobalt M3 `Slider`.
9. `MiniKeyboardPreview`: Crisp programmatic miniature QWERTY preview (zero AI raster artifacts, zero garbled text) parameterized by `KothaKeyColorPalette`.
10. `KothaKeyDestructiveDialog` & `AddSnippetDialog`: Standard `24.dp` rounded modals with pill action buttons.

---

## 7. Do-Not-Break Architectural Guardrails
- **Two Separate Rendering Layers:** `:app` (Jetpack Compose + Material 3) vs. `:ime-service` (pure Custom `View` / `Canvas`). Shared palette data flows only through `:core-design` (no Compose dependency).
- **IME Manifest & Discovery:** Keep `android:label="@string/aa_kothakey_ime_name"` (non-zero slot-0 `0x7f0a0000`, never literal `0` and never shifting into `androidx.core` strings), clean `method.xml` (`en_US` + `bn_BD`), `app/src/main/res/raw/keep.xml`, and `MainActivity.onWindowFocusChanged` live status refresh.
- **Zero-Internet & Privacy Contract:** Zero `INTERNET`, `ACCESS_NETWORK_STATE`, `RECORD_AUDIO`, `VIBRATE`, `READ_CONTACTS` permissions in every build variant (`debug`, `benchmark`, `release`).
- **KMP Purity:** Zero `java.*` / `android.*` imports in `:engine-phonetic` and `:engine-suggestions`.
