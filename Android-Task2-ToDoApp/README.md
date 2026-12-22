# Task 2 — To-Do App with Login

**Track:** Android App Development (Android Task 2) · also has a web version
**Stack:** Android (Java + XML, Gradle, SQLite) · Web (HTML/CSS/JS vanilla + Python stdlib server + SQLite)
**Auth:** PBKDF2-HMAC-SHA256 password hashing (per-user salt), sessions

---

## 1. What this project is
A secure **task manager**: users **sign up / log in**, and each user manages **their own
tasks** stored in a local database. Tasks support a title, notes, an optional **due date +
time**, and track **when they were completed**. Extra views: **Calendar** (month grid →
day tasks), **History** (completed tasks with closed time), **Profile** (avatar/email +
stats), and **Map + GPS** (Leaflet). There's also **task tracking** (Track/Stop) and
**reminders** (start/end times with alerts while the app is open).

Why it matters: it demonstrates **authentication with hashed passwords**, **per-user data
isolation**, a **local relational database (SQLite)**, a multi-screen **activity/flow**
architecture on Android, and a small **backend + JSON API** on the web — plus responsive,
polished UI.

### Core features
- Sign up / login with password validation (≥ 6 chars) and duplicate-email rejection.
- Passwords hashed with **PBKDF2-HMAC-SHA256** (per-user salt, constant-time verify) —
  never stored in plaintext.
- Per-user tasks: add / edit / complete (toggle) / delete; empty states.
- Due date + time per task; a **closed (completed-at) timestamp** when completed.
- **Calendar** view (month grid with per-day counts → tap a day to see that day's tasks).
- **History** view (completed tasks with closed time and due date).
- **Profile** (avatar initials, name, email, total/completed/pending stats).
- **Map + GPS** (location permission + Leaflet map in a WebView; coordinates/accuracy; fallback on denial).
- Task **tracking** (Track/Stop → elapsed/tracked duration).
- **Reminders** (remind-to-start / remind-to-end) → in-app alerts (sound/vibration/notification) while open, repeating until dismissed/completed.
- macOS-style, responsive UI (drawer sidebar + toolbars on Android; sidebar + dropdowns on web).

---

## 2. How it is built (architecture)

### Android (`android/ToDoApp`) — layered
```
app/src/main/java/com/example/todoapp/
├── domain/
│   ├── model/Task.java, User.java        // plain models
│   └── service/PasswordHasher.java       // PBKDF2-HMAC-SHA256 + salt, constant-time verify
├── data/
│   ├── database/AppDatabase.java         // SQLiteOpenHelper (schema v2: due_date, completed_at)
│   └── repository/TaskRepository.java    // task CRUD / query for a user
│   └── repository/UserRepository.java    // user lookup / create / credential check
└── presentation/
    ├── LoginActivity.java, SignupActivity.java   // auth (create session on success)
    ├── TaskListActivity.java          // main list + add/edit dialog + options + drawer sidebar
    ├── CalendarActivity.java          // month grid + day tasks
    ├── HistoryActivity.java           // completed tasks
    ├── ProfileActivity.java           // avatar + stats
    ├── MapActivity.java               // location + Leaflet WebView
    └── SessionManager.java            // persists logged-in user (SharedPreferences)
app/src/main/res/layout/…               // activity_*.xml, dialog_add_task.xml, item_*.xml
app/src/main/res/drawable/…             // bg_card/bg_pill/bg_avatar/… (UI styles)
app/src/main/res/values/{strings,colors,themes,styles}.xml
app/src/main/AndroidManifest.xml        // registers all activities
```
- **Data layer:** `AppDatabase` (SQLite, version 2 with an `ALTER TABLE` upgrade that adds
  `due_date`/`completed_at` while preserving data). `TaskRepository`/`UserRepository`
  encapsulate SQL and are scoped to the logged-in user. `PasswordHasher` does the hashing.
- **Presentation:** each screen is an `Activity`; `SessionManager` holds the current user.
  `TaskListActivity` owns the add/edit dialog, the overflow options (complete/edit/delete),
  and a `DrawerLayout` sidebar; lists use `ListView` with card item layouts.
- Flow: launch → if not logged in, `LoginActivity` (or `SignupActivity`) → on success
  create session → `TaskListActivity`. Other activities guard on the session (redirect to
  login if absent).

### Web (`web/`) — front-end + tiny backend
```
web/index.html     # single-page app: sidebar + views (list/calendar/history/map/profile),
                   #   task form, per-task overflow menus, filter/sort, dropdowns
web/server.py      # stdlib HTTP server + JSON API (signup/login/logout/me/tasks CRUD)
web/todo.db        # SQLite (users, sessions, tasks)
```
- `server.py` serves the static files and a JSON API, persisting to `todo.db`:
  - `users(id, name, email UNIQUE, salt, hash)` — PBKDF2 server-side
  - `sessions(token, user_id)` — random token; browser keeps only the token
  - `tasks(...)` — all task fields incl. due/completed/tracking/reminders
  - API: `POST /api/signup`, `POST /api/login`, `POST /api/logout`, `GET /api/me`,
    `GET|/api/tasks`, `POST /api/tasks`, `PUT /api/tasks/{id}`, `DELETE /api/tasks/{id}`
    (scoped to the token's user; unauthenticated → 401).
- `index.html` talks to `/api/*`, keeps only a session token (not data), and renders the
  views; it includes Leaflet (local `vendor/`) for the map.

### Data flow (both)
```
Sign up/Log in → verify credentials (hash) → create session
        → load user's tasks from DB/API → render list
Add/Edit/Complete/Delete → write to DB/API → re-render
Complete → set completedAt (and clear when uncompleted)
Calendar/History/Profile → query tasks by date/completed → render
Track/Reminders → update tracking/remind timestamps; fire alerts while open
```

---

## 3. Features (detail)
- **Auth:** register/login/validation, hashed passwords, sessions, logout.
- **Tasks:** CRUD, per-user isolation, due date/time, completed timestamp, empty states.
- **Calendar:** month grid with counts → day tasks.
- **History:** completed tasks with closed time + due date.
- **Profile:** avatar/name/email + total/completed/pending stats.
- **Map + GPS:** geolocation + Leaflet map, coordinates/accuracy, graceful fallback.
- **Tracking:** Track/Stop with elapsed/tracked duration.
- **Reminders:** remind start/end → alerts (sound/vibration/notification) while open,
  repeating every ~2 min until dismissed/completed (in-page; background/push needs a
  service worker + web push on web, and AlarmManager/Notification on Android when added).
- **UI/UX:** cards, drawer sidebar + toolbars (Android), sidebar + dropdowns (web),
  responsive, macOS-style palette.

---

## 4. Project structure
```
Android-Task2-ToDoApp/
├── android/ToDoApp/
│   ├── app/src/main/java/com/example/todoapp/   # domain, data, presentation
│   ├── app/src/main/res/                        # layouts, drawables, values
│   ├── app/src/test/java/.../PasswordHasherTest.java
│   └── app/build/outputs/apk/debug/app-debug.apk (build output)
├── web/
│   ├── index.html        # SPA front-end
│   ├── server.py         # stdlib backend + JSON API
│   └── todo.db           # SQLite data
├── README.md
└── screenshots/
```

---

## 5. Build & run

### Android
```bash
cd android/ToDoApp
gradle :app:assembleDebug :app:testDebugUnitTest
# APK: app/build/outputs/apk/debug/app-debug.apk
adb install app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.example.todoapp/.presentation.LoginActivity
```
Requires Android SDK + Gradle.

### Web (backend + front-end)
```bash
cd web
python3 server.py       # serves the app + /api/* JSON API (data in todo.db)
# open http://localhost:8082
```
(Requires Python 3; no external pip packages.)

---

## 6. Tests
`app/src/test/.../PasswordHasherTest.java` — **6 passed, 0 failures**
(PBKDF2 hashing produces a salted hash, verification succeeds, and different salts give
different hashes that still verify).

> Note: the app's other logic is exercised via manual/build verification; the APK was
> installed and exercised on a Pixel 2 (API 34) emulator.

---

## 7. Screenshots
In `screenshots/`:
- `01-tasks.png` — web task list
- `02-calendar.png` — web calendar
- `03-add-task-form.png` — web add-task form
- `04-history.png` — web history
- `05-profile.png` — web profile
- `03-android-todo.png` — Android emulator (signed-in task list with two pending tasks)
- `04-android-todo-profile.png` — Android emulator (profile screen, 2 total / 1 completed / 1 pending)

---

## 8. Notes
- The APK was installed and exercised on a Pixel 2 (API 34) emulator; unit tests pass.
- Reminders fire **while the app/page is open**; true background/push notifications need
  a service worker + Web Push (web) and AlarmManager/Notification channels (Android) when added.
- The web app needs `server.py` running to use the database/API.
