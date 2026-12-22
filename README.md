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

## Architecture & flows

> Diagrams below are [Mermaid](https://mermaid.js.org/) diagrams — render them on GitHub
> (or any Mermaid viewer). Each project has the same pattern: a **pure engine/logic layer**
> separated from the **UI**, with the web version sharing the same concept.

### Repository / system overview
```mermaid
graph TD
  subgraph REPO["OIBSIP repository"]
    T1["Task 1 · Unit Converter"]
    T2["Task 2 · To-Do App with Login"]
    T3["Task 3 · Calculator"]
    T5["Task 5 · Stopwatch"]
  end

  subgraph AND["Android app (Java + XML, Gradle)"]
    direction TB
    UI1["Presentation (Activities/UI)"]
    ENG1["Domain engine (ConverterEngine)"]
    T1 --> UI1 --> ENG1
  end
  subgraph AND2["Android app (To-Do)"]
    direction TB
    AUTH["Login/Signup + SessionManager"]
    REPO2["Repositories (Task/User)"]
    DB2[("SQLite (AppDatabase v2)")]
    UI2["Activities (List/Calendar/History/Profile/Map)"]
    AUTH --> UI2
    UI2 --> REPO2 --> DB2
  end
  subgraph AND3["Android app (Calculator)"]
    direction TB
    UI3["MainActivity (button grid)"]
    ENG3["CalculatorEngine (parser/evaluator)"]
    UI3 --> ENG3
  end
  subgraph AND5["Android app (Stopwatch)"]
    direction TB
    UI5["MainActivity (controls + Handler tick)"]
    ENG5["StopwatchEngine (timing/laps)"]
    UI5 --> ENG5
  end

  subgraph WEB["Web (HTML/CSS/JS)"]
    direction TB
    W1["index.html (SPA)"]
    W2["server.py + todo.db (only for To-Do)"]
    W1 --> W2
  end

  T1 -.-> W1
  T3 -.-> W1
  T5 -.-> W1
  T2 -.-> W1
```

### Shared pattern: engine separated from UI
```mermaid
graph LR
  U["User input / UI events"] --> C["Controller (Activity / JS handler)"]
  C --> E["Engine (pure logic, no Android deps)"]
  E --> R["Result / state"]
  R --> C
  C --> D["Render (UI / DOM)"]
  style E fill:#e8f0ff,stroke:#6200EE
```

### Task 1 · Unit Converter — conversion flow
```mermaid
graph TD
  A["Choose category"] --> B["Build From/To unit lists"]
  B --> C["Enter value"]
  C --> D{"Convert"}
  D --> E{"Temperature?"}
  E -->|yes| F["Convert via Celsius (offset)"]
  E -->|no| G["result = value * fromFactor / toFactor"]
  F --> H["Format + '1 from = X to'"]
  G --> H
  H --> I["Render result + unit"]
```

### Task 2 · To-Do — auth & task flow
```mermaid
graph TD
  S(["Start"]) --> L{Logged in?}
  L -->|no| LOGIN["Login / Signup"]
  LOGIN --> V{Credentials valid?}
  V -->|no| LOGIN
  V -->|yes| SES["Create session (PBKDF2 verify)"]
  SES --> LIST["Task list (own tasks)"]
  LIST --> ACT{Add/Edit/Complete/Delete}
  ACT --> DB[(SQLite / API)]
  DB --> LIST
  LIST --> CAL["Calendar / History / Profile / Map"]
  LIST --> TRK["Track / Reminders"]
  TRK --> DB
  LOGIN -->|logout| END(["End / login"])
```

### Task 3 · Calculator — evaluation flow
```mermaid
graph TD
  P["Button presses (digits/ops/actions/SCI)"] --> E["Build expression string"]
  E --> Q{"= pressed?"}
  Q -->|no| R["Render expression"]
  Q -->|yes| T["Tokenize"]
  T --> PARSE{"Parse & evaluate (precedence, functions)"}
  PARSE --> Z{"Divide by zero?"}
  Z -->|yes| ERR["Show 'Error'"]
  Z -->|no| RES["Result"]
  RES --> R2["Render result"]
  ERR --> R2
  PARSE -->|backspace/clear| E
```

### Task 5 · Stopwatch — timing flow
```mermaid
graph TD
  S["Start"] --> B["Record start time"]
  B --> TICK["Tick (Handler / interval)"]
  TICK --> EL["elapsed = now - start (adjust pauses)"]
  EL --> D["Render display"]
  D --> L{"Lap?"}
  L -->|yes| SPLIT["Record split; update total/best"]
  SPLIT --> D
  L -->|Stop| PAUSE["Pause (keep elapsed)"]
  L -->|Reset| ZERO["Clear elapsed + laps"]
  PAUSE --> TICK
  ZERO --> D
```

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
- APKs were installed and exercised on a Pixel 2 (API 34) emulator; unit tests pass. The
  Android screenshots in each project's `screenshots/` come from that emulator and can be
  regenerated with `python3 tools/capture_android_screenshots.py`.

## Author
RWANGOGA
