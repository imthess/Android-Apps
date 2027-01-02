# Clock

A lightweight, customizable Android clock app built with Kotlin, Jetpack Compose, and Material 3.

[![Download APK](https://img.shields.io/badge/DOWNLOAD-APK-2ea44f?style=for-the-badge&logo=android&logoColor=white)](https://github.com/imthess/Clock/releases/latest/download/Clock.apk)

## Features

- Alarms with 12/24-hour format support, inline numeric keypad editing, specific calendar dates, custom snooze rules, and multi-select bulk actions
- 6 bundled synthesized alarm tones, custom audio picker with instant preview, and tone-synced ring waveforms (no microphone required)
- Multiple countdown timers with inline keypad entry, custom finish screens, and multi-select controls
- Precision stopwatch with live lap tracking and saved local run history
- Interactive day/night world map with live weather updates, optional location tracking, and offline fallback
- Light/dark modes, full HSV custom color themes, 11 animated backgrounds, and minimal home screen widgets

## Download

Click **Download APK** above or grab the latest build from the [Releases](https://github.com/imthess/Clock/releases/latest) page.

## Build from Source

    ./gradlew :app:assembleDebug

The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Permissions

- `INTERNET` / `ACCESS_NETWORK_STATE` for optional live weather updates
- `ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION` for optional **Track My Location**
- `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, and `VIBRATE` for reliable alarms and timers

No microphone or broad storage permissions are used. Media selection uses the Android Photo Picker.
