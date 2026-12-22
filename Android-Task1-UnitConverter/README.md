# Task 1 — Unit Converter

**Track:** Android App Development (Android Task 1) · also has a web version
**Stack:** Android (Java + XML, Gradle) · Web (HTML/CSS/JS, vanilla)
**Engine:** `ConverterEngine` — one shared catalog/formulas for both platforms

---

## 1. What this project is
A **unit converter** that turns a value from one unit into another across many
categories. You pick a **category** (Length, Mass/Weight, Volume, Area, Temperature,
Time, Speed, Data, Money), choose a **From** unit and a **To** unit, type a **value**,
and the **result** updates instantly. It also shows a "1 from = X to" reference and the
target unit symbol.

Why it matters: it demonstrates a **pure, testable conversion engine** (kept separate
from the UI) plus a **category-driven UI** that rebuilds its unit dropdowns per category.
The same engine logic exists in Android (`ConverterEngine.java`) and in the web app
(`index.html`), so the behavior is consistent across platforms.

### Supported categories and units (examples)
- **Length** — mm, cm, m, km, in, ft, yd, mi, nautical mile
- **Mass / Weight** — mg, g, kg, metric ton, oz, lb, stone, carat
- **Volume** — mL, L, m³, gallon (US/UK), quart, pint, cup, fl oz, ft³
- **Area** — mm²…m², hectare, km², in², ft², yd², acre, mi²
- **Temperature** — °C, °F, K (non-linear / offset formulas)
- **Time** — ms, s, min, h, d, week, month (avg), year
- **Speed** — m/s, km/h, mph, ft/s, knot
- **Data** — bit, byte, kB/MB/GB/TB (SI) and KiB/MiB/GiB/TiB (binary)
- **Money** — USD, EUR, GBP, JPY, CNY, INR, CAD, AUD, CHF (fixed reference rates)

### Conversion rules
- Multiplicative units: `result = value × fromFactor / toFactor`.
- **Temperature** is not a plain factor: it goes through Celsius
  (e.g. °F → °C = `(F − 32) × 5/9`; °C → K = `C + 273.15`).
- **Data** distinguishes decimal SI (1000-based) from binary (1024-based).
- **Money** uses a fixed reference table (not live rates).

---

## 2. How it is built (architecture)

### Android (`android/UnitConverterApp`)
Clean split: **domain (engine) vs presentation (UI)**.
```
app/src/main/java/com/example/unitconverterapp/
├── domain/
│   ├── Unit.java              // a unit: category, name, symbol, factor, (temperature flag)
│   └── ConverterEngine.java    // catalog of all units + convert() + temperature handling
└── presentation/
    └── MainActivity.java       // UI: category spinner, from/to spinners, value, result, swap
app/src/main/res/layout/activity_main.xml   // the layout
app/src/main/res/values/{strings,colors,themes}.xml
app/src/main/AndroidManifest.xml
```
- `Unit` is a simple model (name + symbol + factor to a base unit).
- `ConverterEngine` holds the catalog (`Map<Category, List<Unit>>`) and `convert(value,
  from, to)`; for temperature it routes through Celsius. It's pure logic with no Android
  deps, so it's unit-testable on the JVM.
- `MainActivity` wires spinners/inputs to the engine: changing category rebuilds the
  from/to lists; changing value/from/to recomputes and shows the result.

### Web (`web/index.html`)
Single-file app with the same catalog and formulas in JavaScript:
- `C` object maps each category to its units `[name, symbol, factor]`.
- `toBase()` / `fromBase()` handle the multiplicative cases and the temperature offsets.
- `convert()` composes them; the UI rebuilds `<select>` options per category and updates
  the result live on input. (Also a units-reference table and precision dropdown.)

### Data flow (both)
```
User input (category, from, to, value)
        → validate / read
        → engine.convert(value, from, to)
        → format result (+ "1 from = X to" reference)
        → render
```

---

## 3. Features
- Category selector that resets/repopulates the From/To unit dropdowns.
- From/To unit selectors, value input, live result, swap (⇄) buttons.
- "1 from = X to" reference and target-unit symbol; base-unit + unit-count info.
- Precision control (web) and input handling for empty/non-numeric values.
- Units-reference table (web) listing each unit's value in the base unit.
- Copy result (web).

---

## 4. Project structure
```
Android-Task1-UnitConverter/
├── android/UnitConverterApp/        # Android app (Gradle)
│   ├── app/src/main/...             # Java (domain + presentation), res/, AndroidManifest
│   └── app/src/test/.../ConverterEngineTest.java
├── web/index.html                       # web converter
├── README.md
└── screenshots/                         # web captures + Android emulator captures
```

---

## 5. Build & run

### Android
```bash
cd android/UnitConverterApp
gradle :app:assembleDebug :app:testDebugUnitTest
# APK:
#   app/build/outputs/apk/debug/app-debug.apk
adb install app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.example.unitconverterapp/.presentation.MainActivity
```
Requires Android SDK + Gradle (use the project's Gradle/Android Studio).

### Web
```bash
cd web
python3 -m http.server 8083     # open http://localhost:8083
```

---

## 6. Tests
`app/src/test/.../ConverterEngineTest.java` — **12 passed, 0 failures** (length, mass,
°C/°F/K, data SI vs binary, money, same-unit, time, speed, every category has units).

---

## 7. Screenshots
In `screenshots/`:
- `01-converter.png` — web converter (length)
- `02-converter-temperature.png` — web converter (temperature, 100 °C)
- `03-units-table.png` — web units-reference table
- `02-android-unit-converter.png` — Android emulator (length, 250 cm → 2.5 m)
- `03-android-unit-converter-table.png` — Android emulator (temperature, 100 °C → 212 °F)

---

## 8. Notes
- The APK was installed and exercised on a Pixel 2 (API 34) emulator; unit tests pass.
- Money uses a fixed reference table (not live); tiles/data notes are in the UI.
