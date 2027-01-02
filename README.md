# Clock

A customizable Android clock app built with **Kotlin**, **Jetpack Compose**, and **Material 3**. It includes alarms, timers, a lap-recording stopwatch, an interactive day/night world map with live and offline weather forecasting, full HSV theming, animated backgrounds, and tone-synced ring waveforms.

---

## Features

- **Alarms**
  - Respects your **12-hour / 24-hour** clock format in both the list and the alarm editor (hides AM/PM and uses `00–23` in 24-hour mode).
  - Tap the hour or minute number to edit directly with an inline numeric keypad that auto-advances from hour to minute after two digits or **Next**.
  - Schedule one-time alarms on a specific calendar date using the built-in date picker above the weekday strip.
  - Custom snooze interval (1–60 minutes) and snooze repeat count (1–10 times or Forever).
  - 6 bundled synthesized tones (`Aurora`, `Morning Dew`, `Horizon`, `Solar Chime`, `Classic Bell`, `Gentle Tide`), device default, or custom audio file picker with instant tap-to-preview.
  - Per-alarm ring screen background image, full HSV color picker, and background animation toggle.
  - Real-time waveform and pulse visualizer synced directly to the playing alarm tone (no microphone permission required), with On/Off toggles in Settings and on the ring screen.
  - Full-screen ringing dialog that always appears above open editors and stops previews/ringtones immediately when cancelled, saved, deleted, snoozed, or dismissed.
  - Multi-select mode (**Select** button or long-press) with **Select all / Clear** to **Turn on**, **Turn off**, or **Delete** multiple alarms together.
- **Interactive World Clock & Weather**
  - Tap anywhere on the interactive world map to inspect local time, UTC offset, sunrise/sunset, wind, and weather conditions.
  - Real-time solar day/night shading with city lights on the night side and daylight/weather cues on the day side.
  - Optional device location tracking with runtime permission prompt and offline fallback showing cached forecast data plus the last-updated timestamp.
- **Stopwatch & Saved Runs**
  - Precision chronograph stopwatch with live lap tracking that automatically scrolls to keep the latest lap visible first.
  - Save completed runs and laps locally with Room.
- **Timers**
  - Multiple customizable countdown timers with custom tones, finish-screen background color/image/animation, and tone-synced completion waveform.
  - Tap any **HR**, **MIN**, or **SEC** number to enter the duration with an inline auto-advancing numeric keypad.
  - Multi-select mode (**Select** button or long-press) with **Select all / Clear** to **Start**, **Pause**, or **Delete** multiple timers together.
- **Themes & Animated Backgrounds**
  - Quick **Light / Dark Mode** toggle across every screen plus a full **Custom Background Color** picker (preset swatches, Hue, Shade, Brightness, and HEX) with automatic readable contrast.
  - Full **Highlight Color** HSV picker across Settings, Alarms, and Timers.
  - 11 background animation styles: **Sound Wave**, **Music Pulse**, **Geo Shapes**, **Prism Orbit**, **Sonic Rings**, **Glow**, **Pulse**, **Aurora**, **Ripple**, **Stars**, and **Rain** — with global and per-alarm/timer On/Off toggles.
- **Minimal Home Screen Widgets**
  - One classic minimal Android home screen widget available per category (Analog, Day, Digital, Timer, and Stopwatch) via the system widget picker.

---

## Building the APK

### Option 1: GitHub Actions (No Local Setup)
Push this repository to GitHub. The included workflow at `.github/workflows/build-apk.yml` builds an installable Android debug APK you can download from the **Actions** tab artifacts.

### Option 2: Android Studio / Gradle
```bash
./gradlew :app:assembleDebug
```
The compiled APK will be generated at:
```
app/build/outputs/apk/debug/app-debug.apk
```

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose, Material 3, Adaptive Navigation (`NavigationBar` / `NavigationRail`)
- **Persistence:** Room (local SQLite with schema migrations)
- **Networking & Weather:** Live weather fetch with offline cached forecasting and local solar calculations
- **Media:** Bundled synthesized WAV alarm tones, centralized audio playback management, and PCM RMS envelope extraction for audio-synced waveforms
- **Home Screen Widgets:** Android `AppWidgetProvider` with offscreen `Canvas` rendering
- **Images:** Coil 2

---

## Permissions

- `INTERNET` / `ACCESS_NETWORK_STATE` — optional live weather updates.
- `ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION` — optional, requested only when you enable **Track My Location**.
- `POST_NOTIFICATIONS` — alarm and timer notifications on Android 13+.
- `SCHEDULE_EXACT_ALARM` — reliable exact-time alarm and timer alerts.
- `VIBRATE` — alarm and timer vibration feedback.

No microphone (`RECORD_AUDIO`) or broad storage permissions are used. Media selection uses the zero-permission Android Photo Picker.
