# OIBSIP

My Oasis Infobyte SIP internship task submissions, organized in a single repository
using the required folder format `OIBSIP/[Track]-[Task]-[Project]/`.

This repo holds **Android** (Java/XML) and **web** (HTML/CSS/JS) projects built during
the Oasis Infobyte Software Engineering Internship Program (SIP).

## Structure
```
OIBSIP/ (this repo root)
├── README.md
├── Android-Task1-UnitConverter/
│   ├── android/      # UnitConverterApp (Gradle, Java/XML)
│   ├── web/          # web unit converter
│   ├── README.md
│   └── screenshots/
├── Android-Task2-ToDoApp/
│   ├── android/      # ToDoApp (Gradle, Java/XML + SQLite)
│   ├── web/          # web to-do app (+ server.py + todo.db)
│   ├── README.md
│   └── screenshots/
├── Android-Task3-Calculator/
│   ├── android/      # CalculatorApp (Gradle, Java/XML)
│   ├── web/          # web calculator
│   ├── README.md
│   └── screenshots/
└── Android-Task5-Stopwatch/
    ├── android/      # StopwatchApp (Gradle, Java/XML)
    ├── web/          # web stopwatch
    ├── README.md
    └── screenshots/
```

## Projects

### Task index (per-task links)
- [Task 1 · Unit Converter](Android-Task1-UnitConverter/README.md) — android + web + [screenshots](Android-Task1-UnitConverter/screenshots/)
- [Task 2 · To-Do App with Login](Android-Task2-ToDoApp/README.md) — android + web + [screenshots](Android-Task2-ToDoApp/screenshots/)
- [Task 3 · Calculator](Android-Task3-Calculator/README.md) — android + web + [screenshots](Android-Task3-Calculator/screenshots/)
- [Task 5 · Stopwatch](Android-Task5-Stopwatch/README.md) — android + web + [screenshots](Android-Task5-Stopwatch/screenshots/)

### Android (Java + XML, Gradle) — Android App Development track (4 of 5 tasks)
- **Task 1 · Unit Converter** (`Android-Task1-UnitConverter/android`) — converts across
  length, mass/weight, volume, area, temperature, time, speed, data, and money.
- **Task 2 · To-Do App with Login** (`Android-Task2-ToDoApp/android`) — sign-up/login with
  PBKDF2-hashed passwords, per-user SQLite tasks (due dates, closed timestamps, calendar,
  history, tracking, reminders).
- **Task 3 · Calculator** (`Android-Task3-Calculator/android`) — arithmetic, brackets,
  scientific functions, division-by-zero handling.
- **Task 5 · Stopwatch** (`Android-Task5-Stopwatch/android`) — start/stop/reset with laps
  (split/total, best lap).

### Web (HTML/CSS/JS) — versions of each app
- `Android-Task1-UnitConverter/web/` — web unit converter (`:8083`)
- `Android-Task2-ToDoApp/web/` — web to-do app with backend (`server.py` + SQLite `todo.db`, `:8082`)
- `Android-Task3-Calculator/web/` — web calculator (`:8080`)
- `Android-Task5-Stopwatch/web/` — web stopwatch (`:8081`)

## Build / run

### Android (each `android/` folder)
```bash
cd Android-TaskN-<Name>/android
gradle :app:assembleDebug :app:testDebugUnitTest
adb install app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n <package>/.<Activity>
```
(Requires Android SDK + Gradle. Unit tests pass per app.)

### Web (each `web/` folder)
```bash
# calculator
cd Android-Task3-Calculator/web && python3 -m http.server 8080   # :8080
# stopwatch
cd Android-Task5-Stopwatch/web && python3 -m http.server 8081     # :8081
# unit converter
cd Android-Task1-UnitConverter/web && python3 -m http.server 8083 # :8083
# to-do (backend + front-end)
cd Android-Task2-ToDoApp/web && python3 server.py                 # :8082 (data in todo.db)
```

## Notes
- APKs are local build artifacts; run via Android Studio / `adb install`.
- The web ToDo app needs its backend running (`python3 server.py` in its `web/`) to use
  the SQLite database/API.
- The host emulator used here could not boot, so APKs were build-verified (unit tests
  passing) but not installed on a device.

## Author
RWANGOGA
