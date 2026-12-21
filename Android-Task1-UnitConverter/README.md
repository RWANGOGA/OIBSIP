# Android Task 1 — Unit Converter

Track: Android App Development · Task 1 · Unit Converter Application

## Overview
An Android app (Java + XML) that converts values between units across **length,
mass/weight, volume, area, temperature, time, speed, data, and money**. The web version
is in `../web/`.

## Source
- `android/` — the Gradle Android project (`UnitConverterApp`)
  - `domain/ConverterEngine.java` — pure-Java unit catalog + conversion (incl. non-linear
    temperature and SI vs binary data units)
  - `presentation/MainActivity.java` + `res/layout/activity_main.xml` — UI
- `web/` — the web converter (`index.html`)

## Features
- Value input, From/To unit selectors, category selector, live result.
- Input validation (empty/non-numeric handled).
- Temperature offset formulas; data SI (kB/MB/GB) vs binary (KiB/MiB/GiB); money uses a
  fixed reference table.

## Build / run (Android)
```bash
cd android
gradle :app:assembleDebug :app:testDebugUnitTest
adb install app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.example.unitconverterapp/.presentation.MainActivity
```
(Android SDK + Gradle required. Unit tests: 12 passed.)

## Run (web)
```bash
cd ../web && python3 -m http.server 8083   # open http://localhost:8083
```

## Screenshots
Images live in `screenshots/`:
- `01-converter.png` — web converter (length)
- `02-converter-temperature.png` — web converter (temperature, 100 °C)
- `03-units-table.png` — web units-reference table
- `02-android-unit-converter.png` — Android placeholder
- `03-android-unit-converter-table.png` — Android placeholder (units table)

## Notes
The host emulator could not boot, so the APK was build-verified (tests passing) but not
installed on a device.
