#!/usr/bin/env python3
"""Capture real screenshots from the four Android apps on an emulator/device.

The PNGs are written into each task's ``screenshots/`` folder using the existing
``*-android-*.png`` file names, so the Android placeholders are replaced in place.
Web screenshots in the same folders are never touched.

How it works:
  * boots an Android emulator headless if no device is online (or uses the device
    that is already connected),
  * installs each app's already-built debug APK,
  * drives the app UI with ``uiautomator dump`` (find elements by resource id/text)
    and ``adb shell input``,
  * captures the screen with ``adb exec-out screencap -p``.

Requirements: Android SDK (adb, emulator, system image) and the debug APKs built in
``android/*/app/build/outputs/apk/debug/app-debug.apk``.

Examples:
    python3 tools/capture_android_screenshots.py
    python3 tools/capture_android_screenshots.py --only calculator stopwatch
    python3 tools/capture_android_screenshots.py --avd ScreenshotAVD --gpu host
"""

from __future__ import annotations

import argparse
import os
import re
import shutil
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]

TASKS = {
    "unit-converter": {
        "pkg": "com.example.unitconverterapp",
        "activity": ".presentation.MainActivity",
        "apk": ROOT / "Android-Task1-UnitConverter/android/UnitConverterApp/app/build/outputs/apk/debug/app-debug.apk",
        "shots": ROOT / "Android-Task1-UnitConverter/screenshots",
    },
    "todo": {
        "pkg": "com.example.todoapp",
        "activity": ".presentation.LoginActivity",
        "apk": ROOT / "Android-Task2-ToDoApp/android/ToDoApp/app/build/outputs/apk/debug/app-debug.apk",
        "shots": ROOT / "Android-Task2-ToDoApp/screenshots",
    },
    "calculator": {
        "pkg": "com.example.calculatorapp",
        "activity": ".presentation.MainActivity",
        "apk": ROOT / "Android-Task3-Calculator/android/CalculatorApp/app/build/outputs/apk/debug/app-debug.apk",
        "shots": ROOT / "Android-Task3-Calculator/screenshots",
    },
    "stopwatch": {
        "pkg": "com.example.stopwatchapp",
        "activity": ".presentation.MainActivity",
        "apk": ROOT / "Android-Task5-Stopwatch/android/StopwatchApp/app/build/outputs/apk/debug/app-debug.apk",
        "shots": ROOT / "Android-Task5-Stopwatch/screenshots",
    },
}

ORDER = ["unit-converter", "todo", "calculator", "stopwatch"]


class CaptureError(RuntimeError):
    pass


# --------------------------------------------------------------------------- #
# SDK / adb helpers
# --------------------------------------------------------------------------- #
def find_sdk() -> Path:
    for var in ("ANDROID_HOME", "ANDROID_SDK_ROOT"):
        value = os.environ.get(var)
        if value and Path(value).exists():
            return Path(value)
    for candidate in (Path.home() / "Library/Android/sdk", Path.home() / "Android/Sdk"):
        if candidate.exists():
            return candidate
    raise SystemExit("Android SDK not found. Set ANDROID_HOME or ANDROID_SDK_ROOT.")


def run_cmd(cmd: list[str], timeout: float = 60, binary: bool = False,
            input_data: str | None = None):
    if input_data is not None:
        input_data = input_data.encode("utf-8")
    try:
        proc = subprocess.run(
            cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE,
            timeout=timeout, input=input_data, text=False,
        )
    except subprocess.TimeoutExpired as exc:
        raise CaptureError(f"command timed out: {' '.join(cmd[:4])}") from exc
    out = proc.stdout if binary else proc.stdout.decode("utf-8", "replace")
    return out, proc.returncode


BOUNDS_RE = re.compile(r"\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]")


def parse_nodes(xml_bytes: bytes) -> list[dict]:
    try:
        root = ET.fromstring(xml_bytes)
    except ET.ParseError as exc:
        raise CaptureError(f"invalid UI hierarchy XML: {exc}") from exc
    nodes = []
    for el in root.iter("node"):
        match = BOUNDS_RE.search(el.attrib.get("bounds", ""))
        if not match:
            continue
        x1, y1, x2, y2 = map(int, match.groups())
        if x2 <= x1 or y2 <= y1:
            continue
        nodes.append({
            "text": el.attrib.get("text", ""),
            "rid": el.attrib.get("resource-id", ""),
            "desc": el.attrib.get("content-desc", ""),
            "cls": el.attrib.get("class", ""),
            "pkg": el.attrib.get("package", ""),
            "focused": el.attrib.get("focused") == "true",
            "password": el.attrib.get("password") == "true",
            "bounds": (x1, y1, x2, y2),
            "cx": (x1 + x2) // 2,
            "cy": (y1 + y2) // 2,
        })
    return nodes


def find_node(nodes, *, rid=None, text=None, contains=False, cls=None,
              pkg=None, desc=None, focused=None):
    for n in nodes:
        if rid is not None and not (n["rid"] == rid or n["rid"].endswith("/" + rid)):
            continue
        if text is not None:
            if contains:
                if text not in n["text"]:
                    continue
            elif n["text"] != text:
                continue
        if cls is not None and not n["cls"].endswith(cls):
            continue
        if pkg is not None and n["pkg"] != pkg:
            continue
        if desc is not None and n["desc"] != desc:
            continue
        if focused is not None and n["focused"] != focused:
            continue
        return n
    return None


def coords_by_id(nodes) -> dict[str, tuple[int, int]]:
    coords = {}
    for n in nodes:
        rid = n["rid"]
        if "/" in rid:
            coords[rid.rsplit("/", 1)[1]] = (n["cx"], n["cy"])
    return coords


class Device:
    def __init__(self, adb: Path):
        self.adb = str(adb)

    def run(self, *args, timeout: float = 60, binary: bool = False):
        out, _ = run_cmd([self.adb, *map(str, args)], timeout=timeout, binary=binary)
        return out

    def shell(self, *args, timeout: float = 60, binary: bool = False):
        return self.run("shell", *args, timeout=timeout, binary=binary)

    def online_serial(self):
        try:
            out, _ = run_cmd([self.adb, "devices"], timeout=15)
        except CaptureError:
            return None
        for line in out.splitlines()[1:]:
            parts = line.split()
            if len(parts) >= 2 and parts[1] == "device":
                return parts[0]
        return None

    # ---- UI hierarchy ---------------------------------------------------- #
    def nodes(self, retries: int = 6, timeout: float = 60) -> list[dict]:
        last = ""
        for _ in range(retries):
            self.shell("rm", "-f", "/sdcard/window_dump.xml", timeout=20)
            out = self.shell("uiautomator", "dump", "/sdcard/window_dump.xml", timeout=timeout)
            if "dumped to" in out and "ERROR" not in out:
                xml = self.run("exec-out", "cat", "/sdcard/window_dump.xml", timeout=30, binary=True)
                try:
                    return parse_nodes(xml)
                except CaptureError as exc:
                    last = str(exc)
            else:
                last = out.strip()
            time.sleep(3.0)
        raise CaptureError(f"uiautomator dump failed: {last[:200]}")

    def _dismiss_anr(self, nodes: list[dict]) -> bool:
        for rid in ("android:id/aerr_wait", "android:id/aerr_close"):
            node = find_node(nodes, rid=rid)
            if node:
                print("    (dismissing system ANR dialog)", flush=True)
                self.tap_node(node)
                time.sleep(2.0)
                return True
        return False

    def wait_until(self, predicate, timeout: float = 90, what: str = "condition"):
        deadline = time.time() + timeout
        last_error = None
        while time.time() < deadline:
            try:
                nodes = self.nodes()
            except CaptureError as exc:
                last_error = exc
                time.sleep(2.0)
                continue
            if self._dismiss_anr(nodes):
                continue
            result = predicate(nodes)
            if result:
                return result, nodes
            time.sleep(1.5)
        hint = f" ({last_error})" if last_error else ""
        raise CaptureError(f"timed out after {timeout:.0f}s waiting for {what}{hint}")

    def wait_node(self, timeout: float = 90, **kwargs):
        node = find_node

        def predicate(nodes):
            found = node(nodes, **kwargs)
            return found if found else None

        return self.wait_until(predicate, timeout=timeout, what=str(kwargs))

    # ---- input ----------------------------------------------------------- #
    def tap_xy(self, x: int, y: int):
        self.shell("input", "tap", x, y, timeout=25)
        time.sleep(0.35)

    def tap_node(self, node: dict):
        self.tap_xy(node["cx"], node["cy"])

    def tap_rid(self, rid: str, timeout: float = 90):
        node, _ = self.wait_node(rid=rid, timeout=timeout)
        self.tap_node(node)
        return node

    def tap_text(self, text: str, timeout: float = 90, contains: bool = False):
        node, _ = self.wait_node(text=text, contains=contains, timeout=timeout)
        self.tap_node(node)
        return node

    def tap_rid_until(self, rid: str, predicate, timeout: float = 90, attempts: int = 3):
        last = None
        for attempt in range(attempts):
            if attempt:
                self.ensure_display_fresh()
            self.tap_rid(rid, timeout=timeout)
            try:
                return self.wait_until(predicate, timeout=30, what=f"result of tapping {rid!r}")
            except CaptureError as exc:
                last = exc
        raise last

    def tap_text_until(self, text: str, predicate, timeout: float = 90, attempts: int = 3):
        last = None
        for attempt in range(attempts):
            if attempt:
                self.ensure_display_fresh()
            self.tap_text(text, timeout=timeout)
            try:
                return self.wait_until(predicate, timeout=30, what=f"result of tapping {text!r}")
            except CaptureError as exc:
                last = exc
        raise last

    def type_text(self, text: str):
        self.shell("input", "text", str(text).replace(" ", "%s"), timeout=30)
        time.sleep(0.3)

    def type_into(self, rid: str, text: str, timeout: float = 90):
        last_err = None
        for attempt in range(3):
            # The soft keyboard can cover the next field; dismiss it before tapping.
            self.hide_keyboard()
            node, _ = self.wait_node(rid=rid, timeout=timeout)
            self.tap_node(node)
            try:
                self.wait_until(
                    lambda ns: find_node(ns, rid=rid, focused=True),
                    timeout=20, what=f"focus on {rid}",
                )
            except CaptureError as exc:
                last_err = exc
                continue
            if attempt > 0:
                # A previous attempt may have partly filled the field: clear it.
                self.shell("input", "keycombination", "113", "29", timeout=25)  # Ctrl+A
                self.shell("input", "keyevent", "KEYCODE_DEL", timeout=20)
                time.sleep(0.2)
            self.type_text(text)
            time.sleep(0.3)
            try:
                def typed_ok(ns):
                    n = find_node(ns, rid=rid)
                    if not n:
                        return None
                    if n.get("password"):
                        return n if (len(n["text"]) >= len(text) or n["text"] == text) else None
                    return n if n["text"] == text else None
                self.wait_until(typed_ok, timeout=25, what=f"typed value in {rid}")
                return
            except CaptureError as exc:
                last_err = exc
        raise last_err or CaptureError(f"could not type into {rid}")

    def hide_keyboard(self):
        for _ in range(4):
            info = self.shell("dumpsys", "input_method", timeout=30)
            if "mInputShown=" in info:
                shown = "mInputShown=true" in info
            else:
                try:
                    shown = any("inputmethod" in n["pkg"] for n in self.nodes())
                except CaptureError:
                    shown = False
            if not shown:
                time.sleep(0.2)
                return
            self.shell("input", "keyevent", "KEYCODE_BACK", timeout=20)
            time.sleep(0.6)

    # ---- app lifecycle --------------------------------------------------- #
    def ensure_awake(self):
        power = self.shell("dumpsys", "power", timeout=30)
        awake = "mWakefulness=Awake" in power
        if not awake:
            self.shell("input", "keyevent", "KEYCODE_WAKEUP", timeout=25)
            time.sleep(0.6)
        self.shell("wm", "dismiss-keyguard", timeout=25)
        if not awake:
            time.sleep(0.5)

    def _screencap(self) -> bytes:
        data = self.run("exec-out", "screencap", "-p", timeout=60, binary=True)
        if not isinstance(data, bytes) or not data.startswith(b"\x89PNG\r\n\x1a\n"):
            raise CaptureError("screencap did not return PNG data")
        return data

    @staticmethod
    def _looks_blank(data: bytes) -> bool:
        # A black/stale composition is ~12-18 KB; real app screens are > 40 KB.
        # When Pillow is available also count distinct colours for certainty.
        if len(data) < 30_000:
            return True
        try:
            import io
            from PIL import Image
            im = Image.open(io.BytesIO(data)).convert("RGB")
            small = im.resize((270, 480))
            colors = small.getcolors(270 * 480)
            return colors is not None and len(colors) < 200
        except Exception:
            return False

    def refresh_display(self):
        """Power-cycle the screen to force SurfaceFlinger to recompose the display."""
        self.shell("input", "keyevent", "KEYCODE_POWER", timeout=25)
        time.sleep(1.0)
        self.shell("input", "keyevent", "KEYCODE_WAKEUP", timeout=25)
        time.sleep(1.5)
        self.shell("wm", "dismiss-keyguard", timeout=25)
        time.sleep(0.5)

    def ensure_display_fresh(self, attempts: int = 5) -> bytes:
        """Return a non-blank screencap, refreshing the display if it is stale/black."""
        self.ensure_awake()
        last = b""
        for _ in range(attempts):
            try:
                last = self._screencap()
            except CaptureError:
                last = b""
            if last and not self._looks_blank(last):
                return last
            self.refresh_display()
        return last

    def launch(self, pkg: str, activity: str, ready_rid: str, timeout: float = 100):
        self.ensure_awake()
        self.shell("am", "force-stop", pkg, timeout=25)
        time.sleep(1.0)
        last_err = None
        for attempt in range(3):
            out = self.shell("am", "start", "-W", "-n", f"{pkg}/{activity}", timeout=180)
            if "Error:" in out or "Exception" in out:
                last_err = CaptureError(f"failed to launch {pkg}/{activity}: {out.strip()[:200]}")
                if attempt < 2:
                    # Package manager can briefly report the activity as missing
                    # right after an install; give it a moment and try again.
                    time.sleep(2.5)
                    continue
                raise last_err
            time.sleep(2.0)
            try:
                node, nodes = self.wait_node(rid=ready_rid, pkg=pkg, timeout=timeout)
                self.ensure_display_fresh()
                return node, nodes
            except CaptureError as exc:
                last_err = exc
                print(f"    launch attempt {attempt + 1} did not become ready, retrying...", flush=True)
                self.ensure_display_fresh()
                time.sleep(1.0)
        raise last_err

    def start_activity(self, pkg: str, activity: str, ready_rid: str, timeout: float = 80):
        self.ensure_awake()
        out = self.shell("am", "start", "-n", f"{pkg}/{activity}", timeout=90)
        if "Error:" in out or "Exception" in out:
            raise CaptureError(f"failed to start {pkg}/{activity}: {out.strip()[:200]}")
        node, nodes = self.wait_node(rid=ready_rid, pkg=pkg, timeout=timeout)
        time.sleep(1.5)
        self.ensure_display_fresh()
        return node, nodes

    # ---- widgets --------------------------------------------------------- #
    def select_spinner(self, spinner_rid: str, item_text: str, timeout: float = 90):
        self.tap_rid(spinner_rid, timeout=timeout)

        def popup_open(nodes):
            return any(n["cls"].endswith("ListView") for n in nodes)

        def pick_item(nodes):
            lists = [n for n in nodes if n["cls"].endswith("ListView")]
            for n in nodes:
                if n["text"] != item_text or not n["cls"].endswith("TextView"):
                    continue
                x1, y1, x2, y2 = n["bounds"]
                for l in lists:
                    lx1, ly1, lx2, ly2 = l["bounds"]
                    if lx1 <= x1 and x2 <= lx2 and ly1 <= y1 and y2 <= ly2:
                        return n
            return None

        # Wait for the dropdown popup; scroll it if the wanted item is below the fold.
        _, nodes = self.wait_until(popup_open, timeout=timeout,
                                   what=f"spinner dropdown for {spinner_rid!r}")
        node = pick_item(nodes)
        for _ in range(4):
            if node:
                break
            list_node = find_node(nodes, cls="ListView")
            lx1, ly1, lx2, ly2 = list_node["bounds"]
            self.shell("input", "swipe", (lx1 + lx2) // 2, ly2 - 60,
                       (lx1 + lx2) // 2, ly1 + 120, 300, timeout=25)
            time.sleep(0.4)
            nodes = self.nodes()
            node = pick_item(nodes)
        if not node:
            raise CaptureError(f"spinner item {item_text!r} not found in {spinner_rid}")
        self.tap_node(node)
        self.wait_until(
            lambda ns: not popup_open(ns),
            timeout=20, what="spinner popup to close",
        )
        time.sleep(0.3)

    # ---- capture --------------------------------------------------------- #
    def capture(self, path: Path):
        self.ensure_awake()
        data = b""
        for _ in range(4):
            # A display can keep showing a stale frame (e.g. an old launcher shot)
            # even though the current app is on top; power-cycling forces recomposition.
            self.refresh_display()
            time.sleep(0.8)
            try:
                data = self._screencap()
            except CaptureError:
                continue
            if data and not self._looks_blank(data):
                break
        if not data or not data.startswith(b"\x89PNG\r\n\x1a\n"):
            raise CaptureError(f"screencap did not return PNG data for {path.name}")
        if self._looks_blank(data):
            raise CaptureError(f"screencap for {path.name} still looks blank ({len(data)} bytes)")
        path.parent.mkdir(parents=True, exist_ok=True)
        tmp = path.with_name(path.name + ".tmp")
        tmp.write_bytes(data)
        os.replace(tmp, path)
        print(f"    saved {path.relative_to(ROOT)} ({len(data) // 1024} KB)", flush=True)


# --------------------------------------------------------------------------- #
# Emulator management
# --------------------------------------------------------------------------- #
def boot_emulator_if_needed(args, sdk: Path) -> Device:
    adb = sdk / "platform-tools" / "adb"
    if not adb.exists():
        raise SystemExit(f"adb not found at {adb}")
    dev = Device(adb)
    if dev.online_serial():
        print(f"Using connected device: {dev.online_serial()}", flush=True)
        return dev

    emulator = sdk / "emulator" / "emulator"
    avdmanager = sdk / "cmdline-tools/latest/bin/avdmanager"
    if not emulator.exists():
        raise SystemExit(f"emulator not found at {emulator}")

    avds_out, _ = run_cmd([str(emulator), "-list-avds"], timeout=30)
    avds = [line.strip() for line in avds_out.splitlines() if line.strip()]
    avd = args.avd or ("ScreenshotAVD" if "ScreenshotAVD" in avds else (avds[0] if avds else None))

    if avd is None or avd not in avds:
        if not avdmanager.exists():
            raise SystemExit("No AVDs found and avdmanager is unavailable. Create an AVD first.")
        image = "system-images;android-34;google_apis;x86_64"
        image_dir = sdk / "system-images/android-34/google_apis/x86_64"
        if not image_dir.exists():
            raise SystemExit(f"Required system image not installed: {image}")
        target_name = avd or "ScreenshotAVD"
        print(f"Creating AVD {target_name} (Pixel 2, API 34)...", flush=True)
        run_cmd(
            [str(avdmanager), "create", "avd", "-n", target_name,
             "-k", image, "-d", "pixel_2", "--force"],
            timeout=180, input_data="no\n",
        )
        avd = target_name

    log_path = Path(os.environ.get("TMPDIR", "/tmp")) / "android-capture-emulator.log"
    print(f"Booting emulator AVD '{avd}' (log: {log_path})...", flush=True)
    cmd = [
        str(emulator), "-avd", avd,
        "-no-window", "-no-audio", "-no-boot-anim", "-no-snapshot",
        "-no-metrics", "-gpu", args.gpu, "-memory", str(args.memory),
    ]
    with open(log_path, "ab") as log:
        subprocess.Popen(cmd, stdout=log, stderr=subprocess.STDOUT, start_new_session=True)

    deadline = time.time() + args.boot_timeout
    serial = None
    while time.time() < deadline:
        serial = dev.online_serial()
        if serial:
            try:
                boot = dev.shell("getprop", "sys.boot_completed", timeout=20).strip()
            except CaptureError:
                boot = ""
            if boot == "1":
                print(f"Emulator booted ({serial})", flush=True)
                return dev
        time.sleep(3)
    raise SystemExit(f"Emulator did not boot within {args.boot_timeout}s; see {log_path}")


def prepare_device(dev: Device):
    dev.shell("input", "keyevent", "KEYCODE_WAKEUP", timeout=25)
    dev.shell("wm", "dismiss-keyguard", timeout=25)
    time.sleep(0.3)
    dev.shell("settings", "put", "global", "hide_error_dialogs", "1", timeout=25)
    dev.shell("settings", "put", "secure", "anr_show_background", "0", timeout=25)
    dev.shell("settings", "put", "global", "window_animation_scale", "0", timeout=25)
    dev.shell("settings", "put", "global", "transition_animation_scale", "0", timeout=25)
    dev.shell("settings", "put", "global", "animator_duration_scale", "0", timeout=25)
    dev.shell("settings", "put", "system", "screen_off_timeout", "2147483647", timeout=25)
    dev.shell("svc", "power", "stayon", "true", timeout=25)
    # Stop background Google apps from competing for CPU with the app being captured.
    for pkg in (
        "com.google.android.googlequicksearchbox",
        "com.google.android.apps.messaging",
        "com.google.android.gm",
        "com.google.android.youtube",
        "com.google.android.apps.maps",
        "com.google.android.apps.photos",
        "com.android.chrome",
        "com.google.android.calendar",
        "com.google.android.apps.docs",
        "com.google.android.videos",
        "com.google.android.apps.youtube.music",
        "com.google.android.apps.wellbeing",
    ):
        dev.shell("am", "force-stop", pkg, timeout=20)


def install_apk(dev: Device, apk: Path):
    if not apk.exists():
        raise SystemExit(
            f"Missing APK: {apk}\nBuild it first, e.g.:\n"
            f"  cd {apk.parents[5]} && gradle :app:assembleDebug"
        )
    print(f"  installing {apk.name} ({apk.stat().st_size // 1024} KB)...", flush=True)
    last = ""
    for attempt in range(4):
        if attempt:
            time.sleep(3.0)
        try:
            out, _ = run_cmd([dev.adb, "install", "-r", str(apk)], timeout=300)
        except CaptureError as exc:
            last = str(exc)
            continue
        if "Success" in out:
            time.sleep(1.5)
            return
        last = out.strip()
    raise CaptureError(f"adb install failed for {apk}: {last[:300]}")


# --------------------------------------------------------------------------- #
# Per-app capture flows
# --------------------------------------------------------------------------- #
def capture_unit_converter(dev: Device):
    task = TASKS["unit-converter"]
    pkg = task["pkg"]
    shots = task["shots"]

    # 1) Length: 1 mm -> 0.1 cm (matches the web converter screenshot)
    print("  capturing length conversion (1 mm -> 0.1 cm)", flush=True)
    dev.launch(pkg, task["activity"], "fromSpinner")
    dev.select_spinner("fromSpinner", "Millimeter (mm)")
    dev.select_spinner("toSpinner", "Centimeter (cm)")
    dev.hide_keyboard()
    dev.wait_node(rid="result", text="0.1 cm", timeout=45)
    time.sleep(0.6)
    dev.capture(shots / "02-android-unit-converter.png")

    # 2) Units table view in the Temperature category
    print("  capturing units table (Temperature)", flush=True)
    dev.tap_rid("nav_temperature")
    dev.wait_node(rid="tvCategoryTitle", text="Temperature", timeout=30)
    dev.select_spinner("viewModeSpinner", "Units table")
    dev.wait_node(rid="tvCategoryTitle", text="Units table \u2014 Temperature", timeout=30)
    dev.wait_node(text="Celsius", pkg=pkg, timeout=30)
    time.sleep(0.6)
    dev.ensure_display_fresh()
    dev.capture(shots / "03-android-unit-converter-table.png")


def capture_todo(dev: Device):
    task = TASKS["todo"]
    pkg = task["pkg"]
    shots = task["shots"]

    print("  resetting app data and signing up demo account", flush=True)
    dev.shell("am", "force-stop", pkg, timeout=30)
    cleared = dev.shell("pm", "clear", pkg, timeout=60)
    if "Success" not in cleared:
        raise CaptureError(f"pm clear failed for {pkg}: {cleared.strip()[:200]}")
    dev.launch(pkg, task["activity"], "tv_signup", timeout=75)
    dev.tap_rid("tv_signup")
    dev.wait_node(rid="et_name", pkg=pkg, timeout=45)
    dev.type_into("et_name", "Demo User")
    dev.type_into("et_email", "demo@example.com")
    dev.type_into("et_password", "demo123")
    dev.hide_keyboard()
    dev.tap_rid_until(
        "btn_register",
        lambda ns: find_node(ns, rid="btn_add_task", pkg=pkg),
        timeout=60,
    )

    # Newest first sorts by id DESC, so add "Buy milk" first to get
    # "Finish SIP report" on top like the web task list screenshot.
    tasks = [
        ("Buy milk", "Milk for the week"),
        ("Finish SIP report", "Submit by deadline"),
    ]
    for title, notes in tasks:
        print(f"  adding task: {title}", flush=True)
        dev.tap_rid("btn_add_task")
        dev.wait_node(rid="et_task_title", pkg=pkg, timeout=30)
        dev.type_into("et_task_title", title)
        if notes:
            dev.type_into("et_task_notes", notes)
        dev.hide_keyboard()
        dev.tap_rid_until(
            "android:id/button1",  # dialog "SAVE" (button text is uppercase)
            lambda ns, title=title: not find_node(ns, rid="et_task_title")
            and find_node(ns, rid="tv_task_title", text=title, pkg=pkg),
            timeout=45,
        )

    dev.wait_node(rid="tv_task_count", text="2 tasks", pkg=pkg, timeout=30)
    time.sleep(2.6)  # let the "Task added" toast disappear
    dev.capture(shots / "03-android-todo.png")

    print("  marking 'Buy milk' complete", flush=True)
    dev.tap_text_until(
        "Buy milk",
        lambda ns: find_node(ns, text="Mark complete", pkg=pkg),
        timeout=60,
    )
    dev.tap_text("Mark complete")
    dev.wait_until(
        lambda ns: not find_node(ns, text="Mark complete", pkg=pkg),
        timeout=30, what="task options dialog to close",
    )
    time.sleep(1.0)

    print("  opening profile from the sidebar", flush=True)
    dev.tap_rid("drawer_profile")
    dev.wait_node(rid="tv_profile_name", pkg=pkg, timeout=60)
    dev.wait_node(rid="tv_profile_name", text="Demo User", pkg=pkg, timeout=30)
    dev.wait_node(rid="tv_stat_total", text="2", pkg=pkg, timeout=30)
    dev.wait_node(rid="tv_stat_done", text="1", pkg=pkg, timeout=30)
    dev.wait_node(rid="tv_stat_open", text="1", pkg=pkg, timeout=30)
    time.sleep(0.8)
    dev.ensure_display_fresh()
    dev.capture(shots / "04-android-todo-profile.png")


def capture_calculator(dev: Device):
    task = TASKS["calculator"]
    pkg = task["pkg"]
    shots = task["shots"]

    print("  capturing basic calculation (12 x 8 = 96)", flush=True)
    _, nodes = dev.launch(pkg, task["activity"], "tv_display")
    coords = coords_by_id(nodes)
    for rid in ("btn_1", "btn_2", "btn_multiply", "btn_8"):
        dev.tap_xy(*coords[rid])
        time.sleep(0.25)
    dev.tap_xy(*coords["btn_equals"])
    dev.wait_node(rid="tv_display", text="96", pkg=pkg, timeout=30)
    dev.capture(shots / "02-android-calculator.png")

    print("  capturing SCI mode (sqrt(16) = 4)", flush=True)
    dev.tap_xy(*coords["btn_mode"])
    _, nodes = dev.wait_node(rid="btn_sqrt", pkg=pkg, timeout=30)
    coords = coords_by_id(nodes)
    for rid in ("btn_sqrt", "btn_sci_1", "btn_sci_6", "btn_sci_rparen"):
        dev.tap_xy(*coords[rid])
        time.sleep(0.25)
    dev.tap_xy(*coords["btn_sci_equals"])
    dev.wait_node(rid="tv_display", text="4", pkg=pkg, timeout=30)
    dev.capture(shots / "03-android-calculator-sci.png")


def capture_stopwatch(dev: Device):
    task = TASKS["stopwatch"]
    pkg = task["pkg"]
    shots = task["shots"]

    print("  capturing idle stopwatch", flush=True)
    _, nodes = dev.launch(pkg, task["activity"], "tv_display")
    dev.wait_node(rid="tv_display", text="00:00:00.00", pkg=pkg, timeout=30)
    coords = coords_by_id(nodes)
    dev.capture(shots / "02-android-stopwatch.png")

    print("  capturing running stopwatch with laps", flush=True)
    dev.tap_xy(*coords["btn_start"])
    time.sleep(2.2)
    dev.tap_xy(*coords["btn_lap"])
    time.sleep(1.7)
    dev.tap_xy(*coords["btn_lap"])
    time.sleep(2.4)
    dev.tap_xy(*coords["btn_lap"])
    time.sleep(0.4)
    # Capture while the stopwatch is still running: uiautomator cannot dump the
    # hierarchy (no idle state) during the 50 ms display updates, but screencap
    # works, and the running look (Start disabled / Stop active) matches the web.
    dev.capture(shots / "03-android-stopwatch-laps.png")
    dev.tap_xy(*coords["btn_stop"])
    dev.wait_until(
        lambda ns: find_node(ns, text="Lap 1", pkg=pkg)
        and find_node(ns, text="Lap 3", pkg=pkg)
        and find_node(ns, text="3 laps", pkg=pkg),
        timeout=30, what="stopwatch laps",
    )


FLOWS = {
    "unit-converter": capture_unit_converter,
    "todo": capture_todo,
    "calculator": capture_calculator,
    "stopwatch": capture_stopwatch,
}


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--avd", default=os.environ.get("CAPTURE_AVD"),
                        help="AVD name to boot if no device is online (default: ScreenshotAVD)")
    parser.add_argument("--gpu", default="swiftshader_indirect",
                        help="emulator -gpu mode (swiftshader_indirect, host, auto)")
    parser.add_argument("--memory", type=int, default=2048,
                        help="emulator RAM in MB (default: 2048)")
    parser.add_argument("--boot-timeout", type=int, default=900,
                        help="seconds to wait for emulator boot (default: 900)")
    parser.add_argument("--only", nargs="+", choices=ORDER, metavar="APP",
                        help="capture only these apps: " + ", ".join(ORDER))
    parser.add_argument("--no-prepare", action="store_true",
                        help="skip device prep (wake, unlock, animations, force-stop background apps)")
    args = parser.parse_args()

    sdk = find_sdk()
    selected = args.only or ORDER

    dev = boot_emulator_if_needed(args, sdk)
    if not args.no_prepare:
        prepare_device(dev)

    failed = []
    for name in selected:
        task = TASKS[name]
        print(f"\n== {name} ({task['pkg']}) ==", flush=True)
        try:
            install_apk(dev, task["apk"])
            FLOWS[name](dev)
            dev.shell("am", "force-stop", task["pkg"], timeout=20)
        except Exception as exc:  # keep capturing the other apps
            failed.append((name, str(exc)))
            print(f"  FAILED: {exc}", file=sys.stderr, flush=True)

    if failed:
        print("\nFailures:", file=sys.stderr)
        for name, err in failed:
            print(f"  - {name}: {err}", file=sys.stderr)
        return 1
    print("\nAll Android screenshots captured.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
