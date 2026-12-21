# Android Task 5 — Stopwatch

Track: Android App Development · Task 5 · Stopwatch

## Overview
A functional stopwatch (Java + XML) with start, stop/pause, reset, and laps
(split/total, best lap). The web version is in `../web/`.

## Source
- `android/` — the Gradle Android project (`StopwatchApp`)
  - `domain/StopwatchEngine.java` — timing logic (lazy Handler null-guarded for JVM tests)
  - `presentation/MainActivity.java` + `res/layout/activity_main.xml` — UI
- `web/` — the web stopwatch (`index.html`)

## Features
- Large HH:MM:SS (hundredths) display; Start / Stop-Pause / Reset.
- Button state changes; correct onPause/onResume handling.
- Bonus: Lap records split + total, best lap.

## Build / run (Android)
```bash
cd android
gradle :app:assembleDebug :app:testDebugUnitTest
adb install app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.example.stopwatchapp/.presentation.MainActivity
```
(Android SDK + Gradle required. Unit tests: 11 passed.)

## Run (web)
```bash
cd ../web && python3 -m http.server 8081   # open http://localhost:8081
```

## Screenshots
Images live in `screenshots/`:
- `01-stopwatch.png` — web stopwatch (idle)
- `02-running-lap.png` — web stopwatch running with a lap
- `02-android-stopwatch.png` — Android placeholder
- `03-android-stopwatch-laps.png` — Android placeholder (laps)

## Notes
The host emulator could not boot, so the APK was build-verified but not installed here.
