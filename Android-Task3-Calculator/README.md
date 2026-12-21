# Android Task 3 — Calculator

Track: Android App Development · Task 3 · Calculator

## Overview
A clean Android calculator (Java + XML) handling basic arithmetic with a responsive
button grid, plus scientific functions. The web version is in `../web/`.

## Source
- `android/` — the Gradle Android project (`CalculatorApp`)
  - `domain/CalculatorEngine.java` — recursive-descent expression parser (parens, `^`,
    scientific functions, `!`, π/e)
  - `presentation/MainActivity.java` + `res/layout/activity_main.xml` — UI
- `web/` — the web calculator (`index.html`)

## Features
- Display, number/decimal buttons, + − × ÷, equals, clear (C), backspace.
- Division-by-zero handled (shows an error instead of crashing); operator chaining.
- Button grid layout (Grid/Constraint), no crashes on rapid taps.

## Build / run (Android)
```bash
cd android
gradle :app:assembleDebug :app:testDebugUnitTest
adb install app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.example.calculatorapp/.presentation.MainActivity
```
(Android SDK + Gradle required.)

## Run (web)
```bash
cd ../web && python3 -m http.server 8080   # open http://localhost:8080
```

## Screenshots
Images live in `screenshots/`:
- `01-calculator.png` — web calculator (basic)
- `02-scientific-sqrt.png` — web calculator in SCI mode (√16 = 4)
- `02-android-calculator.png` — Android placeholder
- `03-android-calculator-sci.png` — Android placeholder (scientific grid)

## Notes
The host emulator could not boot, so the APK was build-verified but not installed here.
