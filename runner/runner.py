"""
Code runner for the coding-practice feature. Runs inside its own locked-down container (see docker-compose.yml):
no internet, read-only filesystem, non-root user, memory / process limits. The backend sends it a program and a list
of test cases; it compiles if needed, runs the program once per test with strict limits, and reports a verdict per test.

It never stores anything and never returns more than a short slice of the program's output.
"""
import json
import queue
import os
import resource
import shutil
import signal
import subprocess
import tempfile
import threading
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

MAX_CODE = 20_000            # characters of source
MAX_TESTS = 40
MAX_OUT = 64 * 1024          # bytes of program output we keep
COMPILE_TIMEOUT = 20         # seconds
# One unprivileged user id per simultaneous run, so a submission can neither read another student's program nor the
# runner's own files. Runs at the same time are limited to the number of ids (small server).
UIDS = queue.Queue()
for i in range(int(os.environ.get("RUNNER_SLOTS", "2"))):
    UIDS.put(20001 + i)

LANGS = {
    # name: (source file, compile command or None, run command)
    "python": ("main.py", None, ["python3", "-B", "main.py"]),
    "c": ("main.c", ["gcc", "-O2", "-std=c11", "-o", "prog", "main.c", "-lm"], ["./prog"]),
    "cpp": ("main.cpp", ["g++", "-O2", "-std=c++17", "-o", "prog", "main.cpp"], ["./prog"]),
    "java": ("Main.java", ["javac", "-J-Xmx256m", "Main.java"], ["java", "-Xmx128m", "-Xss16m", "-XX:+UseSerialGC", "Main"]),
}


def limits(cpu_seconds, is_java, uid=None):
    def apply():
        os.setsid()                                          # own process group so we can kill everything it starts
        resource.setrlimit(resource.RLIMIT_CPU, (cpu_seconds, cpu_seconds + 1))
        resource.setrlimit(resource.RLIMIT_FSIZE, (1_000_000, 1_000_000))
        resource.setrlimit(resource.RLIMIT_NOFILE, (64, 64))
        resource.setrlimit(resource.RLIMIT_CORE, (0, 0))
        if uid is not None and os.getuid() == 0:             # drop root before any untrusted code runs
            os.setgroups([])
            os.setgid(uid)
            os.setuid(uid)
        if not is_java:                                      # the JVM reserves a lot of address space; it has -Xmx instead
            resource.setrlimit(resource.RLIMIT_AS, (256 * 1024 * 1024, 256 * 1024 * 1024))
            resource.setrlimit(resource.RLIMIT_NPROC, (32, 32))
        else:
            resource.setrlimit(resource.RLIMIT_NPROC, (128, 128))
    return apply


def run_one(cmd, cwd, stdin_text, time_limit, is_java, uid):
    start = time.monotonic()
    p = subprocess.Popen(cmd, cwd=cwd, stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.PIPE,
                         preexec_fn=limits(int(time_limit) + 1, is_java, uid), env={"PATH": os.environ.get("PATH", ""), "HOME": cwd})
    try:
        out, err = p.communicate(stdin_text.encode(), timeout=time_limit * (2.5 if is_java else 1.0) + 0.5)
        timed_out = False
    except subprocess.TimeoutExpired:
        timed_out = True
        out, err = b"", b""
    finally:
        try:
            os.killpg(p.pid, signal.SIGKILL)
        except (ProcessLookupError, PermissionError):
            pass
        if timed_out:
            p.communicate()
    ms = int((time.monotonic() - start) * 1000)
    return p.returncode, out[:MAX_OUT].decode(errors="replace"), err[:2000].decode(errors="replace"), ms, timed_out


def normal(text):
    return "\n".join(line.rstrip() for line in text.replace("\r\n", "\n").strip().split("\n"))


def execute(req, uid):
    lang = LANGS.get(req.get("language"))
    code = req.get("code") or ""
    tests = req.get("tests") or []
    time_limit = max(1, min(int(req.get("timeLimitSeconds", 2)), 5))
    if lang is None:
        return {"error": "Unsupported language"}
    if len(code) > MAX_CODE or len(tests) > MAX_TESTS or not tests:
        return {"error": "Program or test list is too large"}
    src, compile_cmd, run_cmd = lang
    is_java = req["language"] == "java"
    work = tempfile.mkdtemp(prefix="run-", dir="/tmp")
    try:
        os.chmod(work, 0o700)
        with open(os.path.join(work, src), "w") as f:      # write first, then hand the folder to the run's user id
            f.write(code)
        if os.getuid() == 0:
            os.chown(os.path.join(work, src), uid, uid)
            os.chown(work, uid, uid)
        if compile_cmd:
            try:
                c = subprocess.run(compile_cmd, cwd=work, capture_output=True, timeout=COMPILE_TIMEOUT,
                                   preexec_fn=limits(COMPILE_TIMEOUT, True, uid), env={"PATH": os.environ.get("PATH", ""), "HOME": work})
            except subprocess.TimeoutExpired:
                return {"compileError": "Compilation took too long."}
            if c.returncode != 0:
                return {"compileError": (c.stderr or c.stdout).decode(errors="replace")[:2000]}
        results = []
        for t in tests:
            rc, out, err, ms, timed_out = run_one(run_cmd, work, t.get("input", ""), time_limit, is_java, uid)
            if timed_out:
                status = "TIME_LIMIT"
            elif rc != 0:
                status = "RUNTIME_ERROR"
            elif normal(out) == normal(t.get("expected", "")):
                status = "OK"
            else:
                status = "WRONG_ANSWER"
            results.append({"status": status, "ms": ms, "output": out[:2000], "error": err[:500] if status == "RUNTIME_ERROR" else ""})
            if status in ("TIME_LIMIT",):                    # no point running the remaining tests of a hopelessly slow program
                break
        return {"results": results}
    finally:
        shutil.rmtree(work, ignore_errors=True)


class Handler(BaseHTTPRequestHandler):
    def _send(self, code, body):
        data = json.dumps(body).encode()
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def do_GET(self):
        self._send(200, {"ok": True}) if self.path == "/health" else self._send(404, {})

    def do_POST(self):
        if self.path != "/run":
            return self._send(404, {})
        n = int(self.headers.get("Content-Length", "0"))
        if n <= 0 or n > 2_000_000:
            return self._send(400, {"error": "Bad request size"})
        try:
            req = json.loads(self.rfile.read(n))
        except ValueError:
            return self._send(400, {"error": "Bad JSON"})
        try:
            uid = UIDS.get(timeout=30)
        except queue.Empty:
            return self._send(503, {"error": "Runner is busy. Try again in a few seconds."})
        try:
            self._send(200, execute(req, uid))
        except Exception as e:                                # never crash the server on one bad request
            self._send(500, {"error": f"Runner failure: {type(e).__name__}"})
        finally:
            UIDS.put(uid)

    def log_message(self, *args):
        pass


if __name__ == "__main__":
    ThreadingHTTPServer(("0.0.0.0", 9000), Handler).serve_forever()
