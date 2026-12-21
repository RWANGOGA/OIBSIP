import json
import os
import secrets
import sqlite3
import hashlib
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlparse, parse_qs

BASE = os.path.dirname(os.path.abspath(__file__))
WEB = BASE
DB_PATH = os.path.join(BASE, "todo.db")
ITERATIONS = 120000

conn = sqlite3.connect(DB_PATH, check_same_thread=False)
conn.row_factory = sqlite3.Row


def init_db():
    conn.execute("CREATE TABLE IF NOT EXISTS users (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, email TEXT NOT NULL UNIQUE, salt TEXT NOT NULL, hash TEXT NOT NULL)")
    conn.execute("CREATE TABLE IF NOT EXISTS sessions (token TEXT PRIMARY KEY, user_id INTEGER NOT NULL, created_at INTEGER NOT NULL)")
    conn.execute("""CREATE TABLE IF NOT EXISTS tasks (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        user_id INTEGER NOT NULL,
        title TEXT NOT NULL,
        notes TEXT,
        completed INTEGER NOT NULL DEFAULT 0,
        due_date INTEGER NOT NULL DEFAULT 0,
        completed_at INTEGER NOT NULL DEFAULT 0,
        start_at INTEGER NOT NULL DEFAULT 0,
        end_at INTEGER NOT NULL DEFAULT 0,
        remind_start INTEGER NOT NULL DEFAULT 0,
        remind_end INTEGER NOT NULL DEFAULT 0,
        alert_dismissed INTEGER NOT NULL DEFAULT 0,
        start_alert_at INTEGER NOT NULL DEFAULT 0,
        end_alert_at INTEGER NOT NULL DEFAULT 0)""")
    conn.commit()


init_db()


def hash_password(password, salt):
    return hashlib.pbkdf2_hmac("sha256", password.encode(), bytes.fromhex(salt), ITERATIONS).hex()


def make_salt():
    return secrets.token_hex(16)


def new_token():
    return secrets.token_hex(32)


def get_user_by_email(email):
    return conn.execute("SELECT * FROM users WHERE email = ?", (email,)).fetchone()


def get_user_by_id(uid):
    return conn.execute("SELECT * FROM users WHERE id = ?", (uid,)).fetchone()


def row_to_user(r):
    return {"id": r["id"], "name": r["name"], "email": r["email"]}


def row_to_task(r):
    return {
        "id": r["id"], "userId": r["user_id"], "title": r["title"], "notes": r["notes"] or "",
        "completed": bool(r["completed"]), "dueDate": r["due_date"], "completedAt": r["completed_at"],
        "startAt": r["start_at"], "endAt": r["end_at"],
        "remindStart": r["remind_start"], "remindEnd": r["remind_end"],
        "alertDismissed": bool(r["alert_dismissed"]),
        "startAlertAt": r["start_alert_at"], "endAlertAt": r["end_alert_at"],
    }


class Handler(BaseHTTPRequestHandler):
    def _send(self, code, obj):
        body = json.dumps(obj).encode()
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def _read_json(self):
        length = int(self.headers.get("Content-Length") or 0)
        if not length:
            return {}
        try:
            return json.loads(self.rfile.read(length))
        except Exception:
            return {}

    def _user_from_token(self):
        auth = self.headers.get("Authorization") or ""
        token = auth[7:] if auth.startswith("Bearer ") else None
        if not token:
            return None
        row = conn.execute("SELECT user_id FROM sessions WHERE token = ?", (token,)).fetchone()
        if not row:
            return None
        return get_user_by_id(row["user_id"])

    def _require_user(self):
        user = self._user_from_token()
        if not user:
            self._send(401, {"error": "unauthorized"})
            return None
        return user

    def do_GET(self):
        path = urlparse(self.path).path
        if path.startswith("/api/"):
            user = self._require_user()
            if not user:
                return
            if path == "/api/me":
                return self._send(200, row_to_user(user))
            if path == "/api/tasks":
                rows = conn.execute("SELECT * FROM tasks WHERE user_id = ? ORDER BY id DESC", (user["id"],)).fetchall()
                return self._send(200, [row_to_task(r) for r in rows])
            return self._send(404, {"error": "not found"})
        self._serve_static(path)

    def _serve_static(self, path):
        if path == "/":
            path = "/index.html"
        full = os.path.join(WEB, path.lstrip("/"))
        if not os.path.abspath(full).startswith(os.path.abspath(WEB)) or not os.path.isfile(full):
            self.send_response(404)
            self.end_headers()
            return
        with open(full, "rb") as f:
            data = f.read()
        ctype = "text/html"
        if path.endswith(".css"):
            ctype = "text/css"
        elif path.endswith(".js"):
            ctype = "application/javascript"
        elif path.endswith(".svg"):
            ctype = "image/svg+xml"
        self.send_response(200)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def do_POST(self):
        path = urlparse(self.path).path
        body = self._read_json()
        if path == "/api/signup":
            email = (body.get("email") or "").strip().lower()
            name = (body.get("name") or "").strip()
            password = body.get("password") or ""
            if not name or not email or not password or len(password) < 6:
                return self._send(400, {"error": "invalid"})
            if get_user_by_email(email):
                return self._send(409, {"error": "exists"})
            salt = make_salt()
            h = hash_password(password, salt)
            cur = conn.execute("INSERT INTO users (name, email, salt, hash) VALUES (?,?,?,?)", (name, email, salt, h))
            uid = cur.lastrowid
            token = new_token()
            conn.execute("INSERT INTO sessions (token, user_id, created_at) VALUES (?,?,?)", (token, uid, int(__import__("time").time())))
            conn.commit()
            return self._send(200, {"token": token, "user": row_to_user(get_user_by_id(uid))})
        if path == "/api/login":
            email = (body.get("email") or "").strip().lower()
            password = body.get("password") or ""
            user = get_user_by_email(email)
            if not user or hash_password(password, user["salt"]) != user["hash"]:
                return self._send(401, {"error": "invalid"})
            token = new_token()
            conn.execute("INSERT INTO sessions (token, user_id, created_at) VALUES (?,?,?)", (token, user["id"], int(__import__("time").time())))
            conn.commit()
            return self._send(200, {"token": token, "user": row_to_user(user)})
        if path == "/api/logout":
            auth = self.headers.get("Authorization") or ""
            token = auth[7:] if auth.startswith("Bearer ") else None
            if token:
                conn.execute("DELETE FROM sessions WHERE token = ?", (token,))
                conn.commit()
            return self._send(200, {"ok": True})
        if path == "/api/tasks":
            user = self._require_user()
            if not user:
                return
            title = (body.get("title") or "").strip()
            if not title:
                return self._send(400, {"error": "title required"})
            cur = conn.execute(
                "INSERT INTO tasks (user_id, title, notes, due_date, remind_start, remind_end) VALUES (?, ?, ?, ?, ?, ?)",
                (user["id"], title, body.get("notes") or "", body.get("dueDate", 0), body.get("remindStart", 0), body.get("remindEnd", 0)),
            )
            conn.commit()
            row = conn.execute("SELECT * FROM tasks WHERE id = ?", (cur.lastrowid,)).fetchone()
            return self._send(200, row_to_task(row))
        return self._send(404, {"error": "not found"})

    def do_PUT(self):
        path = urlparse(self.path).path
        if not path.startswith("/api/tasks/"):
            return self._send(404, {"error": "not found"})
        user = self._require_user()
        if not user:
            return
        try:
            task_id = int(path.split("/")[-1])
        except ValueError:
            return self._send(400, {"error": "bad id"})
        body = self._read_json()
        conn.execute(
            """UPDATE tasks SET title=?, notes=?, completed=?, due_date=?, completed_at=?,
               start_at=?, end_at=?, remind_start=?, remind_end=?, alert_dismissed=?,
               start_alert_at=?, end_alert_at=? WHERE id=? AND user_id=?""",
            (body.get("title", ""), body.get("notes", ""), 1 if body.get("completed") else 0,
             body.get("dueDate", 0), body.get("completedAt", 0), body.get("startAt", 0), body.get("endAt", 0),
             body.get("remindStart", 0), body.get("remindEnd", 0), 1 if body.get("alertDismissed") else 0,
             body.get("startAlertAt", 0), body.get("endAlertAt", 0), task_id, user["id"]),
        )
        conn.commit()
        row = conn.execute("SELECT * FROM tasks WHERE id=? AND user_id=?", (task_id, user["id"])).fetchone()
        if not row:
            return self._send(404, {"error": "not found"})
        return self._send(200, row_to_task(row))

    def do_DELETE(self):
        path = urlparse(self.path).path
        if not path.startswith("/api/tasks/"):
            return self._send(404, {"error": "not found"})
        user = self._require_user()
        if not user:
            return
        try:
            task_id = int(path.split("/")[-1])
        except ValueError:
            return self._send(400, {"error": "bad id"})
        conn.execute("DELETE FROM tasks WHERE id=? AND user_id=?", (task_id, user["id"]))
        conn.commit()
        return self._send(200, {"ok": True})

    def log_message(self, *args):
        pass


if __name__ == "__main__":
    port = int(os.environ.get("PORT", "8082"))
    print(f"ToDo server on http://localhost:{port}")
    ThreadingHTTPServer(("0.0.0.0", port), Handler).serve_forever()
