# OIBSIP

My Oasis Infobyte SIP internship task submissions, organized in a single repository.

This repo holds the **Android** and **web** projects I built during the Oasis Infobyte
Software Engineering Internship Program (SIP), following the task requirements in the
Oasis Infobyte SIP task list.

## Projects

### Android (Java + XML, Gradle)
- **Unit Converter** (`UnitConverterApp/`) — converts across length, mass/weight, volume,
  area, temperature, time, speed, data, and money. Web version in `UnitConverterApp/web/`.
- **To-Do App with Login** (`ToDoApp/`) — sign-up/login with hashed passwords (PBKDF2),
  per-user tasks in SQLite (due dates, completed timestamps, calendar, history),
  task tracking and reminders. Web version in `todo-web/` (with a Python/Flask-style
  stdlib `server.py` + SQLite backend).
- **Calculator** (`CalculatorApp/`) — arithmetic with decimals, brackets, and scientific
  functions. Web version in `calculator-web/`.
- **Stopwatch** (`StopwatchApp/`) — start/stop/reset timing with laps (split/total, best
  lap). Web version in `stopwatch-web/`.

### Web (HTML/CSS/JS)
- `calculator-web/` — web calculator
- `stopwatch-web/` — web stopwatch
- `todo-web/` — web to-do app with backend (`server.py` + SQLite `todo.db`)
- `UnitConverterApp/web/` — web unit converter

## Repository purpose
- Single repository for all SIP task submissions (per Oasis Infobyte guidelines).
- Each project can be organized under task folders (e.g. `Android-Task1-UnitConverter/`)
  with its own `README.md`, source code, and screenshots.

## Notes
- APKs are local build artifacts; run via Android Studio / `adb install`.
- The web ToDo app needs its backend running (`python3 server.py` in `todo-web/`) to use
  its SQLite database/API.
- The host emulator used here could not boot, so APKs were build-verified (unit tests
  passing) but not installed on a device.

## Author
RWANGOGA
