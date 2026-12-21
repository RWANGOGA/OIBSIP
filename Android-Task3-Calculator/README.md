# Task 3 — Calculator

**Track:** Android App Development (Android Task 3) · also has a web version
**Stack:** Android (Java + XML, Gradle) · Web (HTML/CSS/JS, vanilla)
**Engine:** `CalculatorEngine` — a small expression parser/evaluator (shared concept across platforms)

---

## 1. What this project is
A **calculator**: enter numbers and operators, and it evaluates the expression and shows
the result. It supports basic arithmetic (`+ − × ÷`), decimals, parentheses, operator
chaining (e.g. `2 + 3 × 4` with correct precedence), scientific functions (trig, log,
powers, roots, constants, factorial), and handles **division by zero** by showing
`Error` instead of crashing. There's a standard mode and a **scientific mode**.

Why it matters: it demonstrates a **tokenizer + recursive-descent parser/evaluator**
kept separate from the UI, plus robust edge-case handling (precedence, decimals,
backspace, clear, divide-by-zero).

### Supported behavior
- Digits, decimal point, `+ − × ÷`, parentheses, `=`, `AC` (clear), `⌫` (backspace).
- Operator precedence (`× ÷` before `+ −`) and left-to-right for equal precedence.
- Scientific (SCI mode): `sin cos tan`, `log ln`, `sqrt`, `x^y`, `x²`, `x³`, `1/x`,
  `π`, `e`, `n!`, sign toggle.
- Division by zero → display `Error`.

---

## 2. How it is built (architecture)

### Android (`android/CalculatorApp`)
```
app/src/main/java/com/example/calculatorapp/
├── domain/
│   └── CalculatorEngine.java    // tokenizer + parser/evaluator (no Android deps)
└── presentation/
    └── MainActivity.java        // button grid → feeds the engine, shows result
app/src/main/res/layout/activity_main.xml   // display + button grids (basic + SCI)
app/src/main/res/values/{strings,colors,themes,styles}.xml
app/src/main/AndroidManifest.xml
```
- `CalculatorEngine` keeps an expression string and exposes `inputDigit(char)`,
  `inputOperator(String)`, `inputDecimal()`, `backspace()`, `clear()`, `evaluate()`,
  `getExpression()`. `evaluate()` tokenizes the string and parses it with precedence
  (and handles scientific functions/constants and `!`). No Android dependencies → JVM-testable.
- `MainActivity` maps button clicks (digits/operators/actions/SCI toggles) to engine
  calls and updates the display/expression text. It handles rapid taps by updating state
  immutably per click.

### Web (`web/index.html`)
Same idea in one file: a display/expression area, a basic keypad, and a collapsible
**SCI** keypad (`#sciGrid`) with buttons bound to functions/constants. JS evaluates the
expression (with precedence and the scientific operations) and renders the result.

### Data flow (both)
```
Button click → engine input (digit/operator/action/function)
        → update expression string / state
        → (on =) evaluate → result
        → render display + expression
On divide-by-zero → show "Error"
```

---

## 3. Features
- Basic arithmetic, decimals, parentheses, chaining, correct precedence.
- Clear (AC), backspace (⌫), equals.
- Scientific mode: trig, logs, roots, powers, square/cube, reciprocal, π/e, factorial, sign.
- Division-by-zero → `Error` (no crash).
- Button-grid layouts (basic + scientific), responsive.

---

## 4. Project structure
```
Android-Task3-Calculator/
├── android/CalculatorApp/
│   ├── app/src/main/...      # Java (domain CalculatorEngine + presentation MainActivity), res/, manifest
│   └── app/src/test/.../CalculatorEngineTest.java
├── web/index.html              # web calculator (basic + SCI keypad)
├── README.md
└── screenshots/
```

---

## 5. Build & run

### Android
```bash
cd android/CalculatorApp
gradle :app:assembleDebug :app:testDebugUnitTest
# APK: app/build/outputs/apk/debug/app-debug.apk
adb install app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.example.calculatorapp/.presentation.MainActivity
```
Requires Android SDK + Gradle.

### Web
```bash
cd web
python3 -m http.server 8080     # open http://localhost:8080
```

---

## 6. Tests
`app/src/test/.../CalculatorEngineTest.java` — **11 passed, 0 failures** (addition,
subtraction, multiplication, division, divide-by-zero → Error, precedence, decimals,
backspace, clear, empty → 0, chained operations).

> Note: the test uses single-digit `inputDigit` calls and ASCII operators (`-`, `*`, `/`),
> matching the engine's API.

---

## 7. Screenshots
In `screenshots/`:
- `01-calculator.png` — web calculator (basic)
- `02-scientific-sqrt.png` — web calculator in SCI mode (√16 = 4)
- `02-android-calculator.png` — Android placeholder
- `03-android-calculator-sci.png` — Android placeholder (scientific grid)

---

## 8. Notes
- The host emulator could not boot, so the APK was **build-verified** (tests passing) but
  not installed on a device.
