# Task 5 — Stopwatch

**Track:** Android App Development (Android Task 5) · also has a web version
**Stack:** Android (Java + XML, Gradle) · Web (HTML/CSS/JS, vanilla)
**Engine:** `StopwatchEngine` — timing logic (shared concept across platforms)

---

## 1. What this project is
A **stopwatch**: start, stop/pause, and reset, with an elapsed-time display and **laps**
(recording split times and the best lap). It demonstrates accurate timing on the UI thread
and correct **lifecycle** handling (pause/resume) so the timer behaves when the user
leaves/returns.

Why it matters: it shows how to drive a repeating UI update (a `Handler`/`Runnable` on
Android, or `requestAnimationFrame`/interval on web), format time, and track lap/split
data — with the timing logic isolated and unit-tested.

### Behavior
- Large `HH:MM:SS.cc` (hundredths) elapsed display.
- **Start** begins (or resumes) the timer; **Stop** pauses it; **Reset** stops and zeroes it.
- Button states change (e.g. Start disabled while running, Stop active, etc.).
- **Lap** records the current elapsed time as a lap (split) and updates the total/best lap.
- Timer keeps running correctly across onPause/onResume (Android).

---

## 2. How it is built (architecture)

### Android (`android/StopwatchApp`)
```
app/src/main/java/com/example/stopwatchapp/
├── domain/
│   └── StopwatchEngine.java     // timing state + elapsed/lap logic (no Android deps)
└── presentation/
    └── MainActivity.java        // start/stop/reset/lap controls, updates display via Handler
app/src/main/res/layout/activity_main.xml   // time display + controls + laps list
app/src/main/res/layout/item_lap.xml        // each row in the laps list
app/src/main/res/values/{strings,colors,themes,styles}.xml
app/src/main/AndroidManifest.xml
```
- `StopwatchEngine` holds the timing state (start/last/elapsed, laps) and computes
  elapsed/lap/best values; it's pure logic (no Android deps) so it's JVM-testable. Its
  Handler use is null-guarded so it can run in tests.
- `MainActivity` drives a `Handler`/`Runnable` on the main thread to tick the display
  (~every 10–100 ms), handles button actions (start/stop/reset/lap), updates the laps
  list, and manages `onPause`/`onResume` so timing stays correct when leaving/returning.

### Web (`web/index.html`)
Single-file stopwatch: a display, Start/Stop/Reset/Lap buttons, and a laps list. JS uses a
repeating update (interval/animation frame) to tick the elapsed time and records laps.

### Data flow (both)
```
Start → begin timing (base time)
Tick   → elapsed = now - start (adjusting for pauses) → render display
Lap    → record current elapsed as a split; update total/best
Reset  → clear elapsed and laps
```

---

## 3. Features
- Start / Stop-pause / Reset with responsive button states.
- Hundredths precision display.
- Lap(s): split times, total, best lap; scrollable laps list.
- Lifecycle-safe (Android) so navigation away/return doesn't corrupt timing.
- Responsive layout.

---

## 4. Project structure
```
Android-Task5-Stopwatch/
├── android/StopwatchApp/
│   ├── app/src/main/...      # Java (domain StopwatchEngine + presentation MainActivity), res/, manifest
│   └── app/src/test/.../StopwatchEngineTest.java
├── web/index.html            # web stopwatch
├── README.md
└── screenshots/
```

---

## 5. Build & run

### Android
```bash
cd android/StopwatchApp
gradle :app:assembleDebug :app:testDebugUnitTest
# APK: app/build/outputs/apk/debug/app-debug.apk
adb install app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.example.stopwatchapp/.presentation.MainActivity
```
Requires Android SDK + Gradle.

### Web
```bash
cd web
python3 -m http.server 8081     # open http://localhost:8081
```

---

## 6. Tests
`app/src/test/.../StopwatchEngineTest.java` — **11 passed, 0 failures** (elapsed/lap/best
behavior and reset).

---

## 7. Screenshots
In `screenshots/`:
- `01-stopwatch.png` — web stopwatch (idle)
- `02-running-lap.png` — web stopwatch running with a lap
- `02-android-stopwatch.png` — Android placeholder
- `03-android-stopwatch-laps.png` — Android placeholder (laps)

---

## 8. Notes
- The host emulator could not boot, so the APK was **build-verified** (tests passing) but
  not installed on a device.
