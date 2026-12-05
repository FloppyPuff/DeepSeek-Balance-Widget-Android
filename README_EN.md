<div align="center">

<h1>DeepSeek Balance</h1>

<p><strong>A lightweight, privacy-first Android app &amp; Glance widget for monitoring your DeepSeek API balance.</strong></p>
<p>Direct API connection · Hardware-backed Keystore encryption · One-tap privacy masking · ~2.91 MB APK</p>

<p>
  <a href="https://github.com/FloppyPuff/DeepSeek-Balance-Widget-Android/releases/latest">
    <img src="https://img.shields.io/github/v/release/FloppyPuff/DeepSeek-Balance-Widget-Android?label=Release&color=3B5BFD&style=flat-square" alt="Latest Release" />
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-Apache--2.0-059669?style=flat-square" alt="Apache-2.0 License" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-1F2937?style=flat-square" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/APK-~2.89%20MB%20(R8)-3B5BFD?style=flat-square" alt="Release APK Size" />
</p>

<p>
  <a href="README.md">简体中文</a> · <strong>English</strong> · <a href="https://github.com/FloppyPuff/DeepSeek-Balance-Widget-Android/releases/latest">Download Latest APK</a> · <a href="https://floppypuff.github.io/DeepSeek-Balance-Widget-Android/">Live 1:1 Showcase &amp; Promo Studio</a>
</p>

</div>

> [!NOTE]
> **Unofficial Open-Source Utility**: This is an independent, community open-source project built for monitoring your own DeepSeek API quota. It is not affiliated with or endorsed by DeepSeek.

---

## Features

### 1. Adaptive Home Screen Widgets (`2×1` to `4×4`)
- **Responsive Glance layouts**: Automatically adapts across compact strips (`2×1`, `3×1`, `4×1`), balanced `2×2` cards, and tall `2×4`–`4×4` layouts.
- **Custom typography engine**: Uses a Canvas renderer with variable `Space Grotesk` (`SemiBold 600` integers / `Medium 500` decimals) so figures never clip on compact rows and keep zero vertical shift when toggling privacy mode.
- **Breakdown & multi-currency**: Displays total available balance alongside a recessed **Granted / Top-up** tray, supporting both **CNY (`¥`)** and **USD (`$`)** (automatically prioritizes currencies with positive balances).
- **Wide `3×2 / 4×2` two-column layout**: Both columns fill the card height — the balance stays vertically centred while the breakdown tray stretches, with spare height distributed between rows; `4×2` gets its own "label left / amount right" rows and a wider tray so the stretched layout has no hollow middle.

### 2. Zero-Shift Privacy Masking (`¥••••`)
- **Hide amounts in public**: Mask balances across both home widgets and the companion app with neutral geometric dots (`¥••••`).
- **5-second temporary peek**: Tap the balance hero or eye icon directly on the home screen widget to reveal plain numbers for **5 seconds** before auto-re-masking (tap again to mask immediately), with zero press ripple artifact.

### 3. Quick Settings Tile
- Built-in `DeepSeekTileService` lets you check your live (or masked) balance from Android's Quick Settings shade and trigger a silent background sync with a single tap.

### 4. Linen Cobalt Companion App (120Hz Tuned)
- **Swipeable 2-tab architecture**: Smooth `HorizontalPager` (`Balance` / `Settings`) synced with a floating capsule pill, featuring a `2×2 ↔ 2×1` morphing widget preview card, dedicated API key advice, and quick links to the DeepSeek console.
- **Full bilingual UI & Light/Dark themes**: In-app language switcher (`System` / `中文` / `English`, integrated with Android 13+ `locales_config.xml`) plus independent **Widget Labels** (`Auto` / `中文` / `English`), paired with Linen Light & Obsidian Dark themes.
- **Custom low-balance alerts & haptics**: Quick presets (`2 / 5 / 10 / 20 / 50`) or any custom threshold, red status beacon highlights, 24-hour anti-spam low-balance notifications, graded `LinenHaptics` feedback, and automatic Reduced Motion support.
- **In-app GitHub Release updater**: Checks latest GitHub Releases (with a 24-hour auto-check cooldown) and downloads + launches the Android system installer directly via `FileProvider`.
- **Refresh feedback & edge haptics**: Pulling draws a progress ring in the top capsule, which expands to "Syncing…" and resolves into a check/exclamation; on completion the card runs a diagonal shine sweep and a subtle rebound; scrolling into the top or bottom edge gives a light tick, and every tappable row (list rows, check-update, remove-key) shares the same haptic feedback.

---

## Security & Power Architecture

| Principle | Implementation |
| :--- | :--- |
| **Zero-Plaintext Policy** | Your API key is stored exclusively inside `EncryptedSharedPreferences` backed by Android Keystore (`AES-256-GCM`), and is **never** written to Glance DataStore preferences or `BalanceCache`. |
| **Direct Official Requests** | Connects directly to `https://api.deepseek.com/user/balance` — no backend, telemetry, or relay servers. Removing your key wipes credentials and cached balances locally. |
| **Manual-First Sync** | Sync interval options: **Manual (default)**, `15m`, `30m`, `1h`, and `2h`. Manual mode cancels WorkManager periodic jobs and skips background wakeups. |
| **Battery-Friendly Scheduling** | Auto-sync honors `RequiresBatteryNotLow`, adaptive flex windows, 15-minute exponential backoff, 15-second broadcast burst deduplication, Power Save mode checks, and automatic cancellation when no widgets are active. |
| **Ultra-Compact Binary** | Shared low-footprint `OkHttpClient` pool (60s idle eviction) plus full R8 code & resource shrinking keeps the signed Release APK around **2.91 MB**. |

---

## Tech Stack & Local Build

- **Language & Build**: Kotlin `2.4.10` · AGP `9.1.1` · `minSdk 26` / `targetSdk 37` · R8 Minify & Resource Shrinking
- **UI & Widgets**: Jetpack Compose (BOM `2026.09.00`) · Material 3 · Jetpack Glance `1.1.1`
- **Background & Storage**: WorkManager `2.10.1` · AndroidX Security Crypto `1.1.0-alpha06` · DataStore `1.1.3`
- **Networking & JSON**: OkHttp `4.12.0` · Kotlin Coroutines `1.10.1` · Kotlinx Serialization `1.8.0`

```bash
# Run unit tests (12 suites / 63 tests)
./gradlew testDebugUnitTest

# On-device UI smoke tests (3 tests, device required)
./gradlew connectedDebugAndroidTest

# Build R8-shrunk Release APK
./gradlew assembleRelease
```

> Signed release outputs are written to `app/build/outputs/apk/release/app-release.apk`.

---

## Live Interactive Showcase &amp; Promo Studio

Live via GitHub Pages: **[Open the 1:1 Showcase &amp; X Promo Studio](https://floppypuff.github.io/DeepSeek-Balance-Widget-Android/)** (source in [docs/index.html](docs/index.html), also works directly in any local browser):
- Toggle **Light Linen / Dark Obsidian**, **Balance states (Normal / Masked `¥••••` / Low / Unconfigured)**, **EN / 中文**, and **`¥ CNY / $ USD`** in real time;
- One-click **high-DPI PNG export** for Companion App (`Balance` + `Settings`), Widget + Quick Settings Tile matrices, and `16:9` X (Twitter) launch posters &amp; dual showcases.

---

## License & Credits

- **Repository**: [FloppyPuff/DeepSeek-Balance-Widget-Android](https://github.com/FloppyPuff/DeepSeek-Balance-Widget-Android)
- **License**: [Apache License 2.0](LICENSE)
- **Typography**: [Space Grotesk](https://github.com/floriankarsten/space-grotesk) (SIL Open Font License 1.1)
