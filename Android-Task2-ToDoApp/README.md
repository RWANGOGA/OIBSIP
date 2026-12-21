# Android Task 2 — To-Do App with Login

Track: Android App Development · Task 2 · To-Do App with Login

## Overview
A secure task manager: users sign up / log in (hashed passwords), and each user manages
their own tasks in a local SQLite database. Includes due dates, completed timestamps,
a calendar view, history, task tracking (Track/Stop), and reminders. The web version is
in `../web/`.

## Source
- `android/` — the Gradle Android project (`ToDoApp`)
  - `data/database/AppDatabase.java` (SQLite), `data/repository/*`, `domain/service/PasswordHasher.java`
    (PBKDF2-HMAC-SHA256), `presentation/*` (Login/Signup/TaskList/Calendar/History/Profile/Map)
  - `TaskListActivity` uses a drawer sidebar + toolbars; cards for tasks
- `web/` — the web to-do app (`index.html` + `server.py` + `todo.db`)

## Features
- Sign-up / login with PBKDF2 password hashing (no plaintext), session persistence.
- Per-user tasks (add/edit/complete/delete), due date + time, closed timestamp.
- Calendar (month grid → day tasks), History (completed with closed time), Profile stats,
  Map + GPS (Leaflet in a WebView).
- Task tracking (Track/Stop) and reminders (sound/vibration/notification while open).
- Empty states, responsive layouts, macOS-style UI.

## Build / run (Android)
```bash
cd android
gradle :app:assembleDebug :app:testDebugUnitTest
adb install app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.example.todoapp/.presentation.LoginActivity
```
(Android SDK + Gradle required. Unit tests: 6 passed.)

## Run (web)
```bash
cd ../web && python3 server.py   # serves the app + /api/* JSON API (data in todo.db)
# open http://localhost:8082
```

## Screenshots
Images live in `screenshots/`:
- `01-tasks.png` — web task list
- `02-calendar.png` — web calendar
- `03-add-task-form.png` — web add-task form
- `04-history.png` — web history
- `05-profile.png` — web profile
- `03-android-todo.png` — Android placeholder
- `04-android-todo-profile.png` — Android placeholder (profile)

## Notes
The host emulator could not boot, so the APK was build-verified (tests passing) but not
installed on a device.
